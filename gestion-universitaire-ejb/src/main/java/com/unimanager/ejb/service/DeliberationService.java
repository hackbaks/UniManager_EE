package com.unimanager.ejb.service;

import com.unimanager.ejb.config.ConfigurationSystem;
import com.unimanager.ejb.dao.BulletinDao;
import com.unimanager.ejb.dao.ClasseDao;
import com.unimanager.ejb.dao.NoteDao;
import com.unimanager.ejb.dao.UEDao;
import com.unimanager.ejb.dto.ResultatEtudiant;
import com.unimanager.ejb.entity.*;
import com.unimanager.ejb.exception.BusinessException;
import com.unimanager.ejb.security.Roles;
import jakarta.annotation.security.RolesAllowed;
import jakarta.ejb.Stateless;
import jakarta.inject.Inject;

import java.util.List;
import java.util.TreeSet;
import java.util.stream.Collectors;

/**
 * Délibérations automatiques et validation des résultats (Directeur des Études).
 * La validation calcule les moyennes semestrielles et annuelles, la décision (admis, admis avec dette,
 * redouble, ajourné) et le classement ; elle persiste les bulletins puis publie un message JMS par bulletin :
 * le MDB génère les PDF et envoie les emails de façon asynchrone.
 */
@Stateless
@RolesAllowed(Roles.DIRECTEUR)
public class DeliberationService {

    @Inject
    private CalculMoyenneService calcul;
    @Inject
    private BulletinDao bulletinDao;
    @Inject
    private ClasseDao classeDao;
    @Inject
    private UEDao ueDao;
    @Inject
    private NoteDao noteDao;
    @Inject
    private ConfigurationSystem config;
    @Inject
    private NotificationService notifications;
    @Inject
    private AuditService audit;
    @Inject
    private IdentiteService identite;

    /** Numéros de semestre présents dans la classe (d'après ses UE). */
    public List<Integer> semestres(Long classeId) {
        return new TreeSet<>(ueDao.findByClasse(classeId).stream().map(UE::getSemestre).collect(Collectors.toList()))
                .stream().collect(Collectors.toList());
    }

    /** Simulation de délibération (non persistée). semestre = 0 pour l'année complète. */
    public List<ResultatEtudiant> deliberer(Long classeId, SessionNote session, int semestre) {
        classeDao.require(classeId);
        return calcul.pourClasse(classeId, config.anneeAcademique(), session, semestre);
    }

    public boolean estValide(Long classeId, SessionNote session) {
        return bulletinDao.classeValidee(classeId, config.anneeAcademique(), session);
    }

    /** Notes saisies mais pas encore validées par les enseignants (bloquent la validation). */
    public long notesNonValidees(Long classeId, SessionNote session) {
        return noteDao.countNonValidees(classeId, config.anneeAcademique(), session);
    }

    /** @return nombre d'étudiants dont les résultats ont été validés */
    public int valider(Long classeId, SessionNote session) {
        Classe classe = classeDao.require(classeId);
        String annee = config.anneeAcademique();
        if (estValide(classeId, session)) {
            throw new BusinessException("Les résultats de " + classe.getCode() + " sont déjà validés (" + session.getLibelle().toLowerCase() + ", " + annee + ")");
        }
        if (session == SessionNote.RATTRAPAGE && !estValide(classeId, SessionNote.NORMALE)) {
            throw new BusinessException("Validez d'abord les résultats de la session normale");
        }
        long nonValidees = notesNonValidees(classeId, session);
        if (nonValidees > 0) {
            throw new BusinessException("Validation impossible : " + nonValidees
                    + " note(s) n'ont pas encore été validées par les enseignants");
        }
        List<ResultatEtudiant> annuels = calcul.pourClasse(classeId, annee, session, 0);
        if (annuels.isEmpty()) {
            throw new BusinessException("Aucun étudiant inscrit (inscription validée) dans " + classe.getCode() + " pour " + annee);
        }
        List<String> incomplets = annuels.stream().filter(r -> !r.getCalcul().isComplet())
                .map(r -> r.getEtudiant().getMatricule()).collect(Collectors.toList());
        if (!incomplets.isEmpty()) {
            throw new BusinessException("Validation impossible : notes manquantes pour " + incomplets.size()
                    + " étudiant(s) (" + String.join(", ", incomplets) + ")");
        }
        String directeur = identite.login();
        enregistrer(classe, annee, session, TypeBulletin.ANNUEL, 0, annuels, directeur);
        for (int semestre : semestres(classeId)) {
            enregistrer(classe, annee, session, TypeBulletin.SEMESTRIEL, semestre,
                    calcul.pourClasse(classeId, annee, session, semestre), directeur);
        }
        for (ResultatEtudiant r : annuels) {
            Etudiant e = r.getEtudiant();
            notifications.notifier(NotificationService.TYPE_RESULTATS,
                    e.getUtilisateur() == null ? null : e.getUtilisateur().getLogin(), e.getEmail(),
                    "UniManager — résultats " + annee + " publiés",
                    "Bonjour " + e.getNomComplet() + ",\n\nVos résultats (" + session.getLibelle().toLowerCase() + ", " + annee
                            + ") sont publiés : moyenne " + r.getCalcul().getMoyenneGenerale() + "/20 — "
                            + r.getCalcul().getDecision().getLibelle() + ", rang " + r.getRang() + "/" + r.getEffectif()
                            + ".\nVotre bulletin vous sera envoyé dès qu'il sera généré.", null);
        }
        audit.log("RESULTATS_VALIDES", "Classe", classeId, classe.getCode() + " " + annee + " " + session
                + " : " + annuels.size() + " étudiants");
        config.invalidate("stats.");
        return annuels.size();
    }

    private void enregistrer(Classe classe, String annee, SessionNote session, TypeBulletin type, int semestre,
                             List<ResultatEtudiant> resultats, String directeur) {
        for (ResultatEtudiant r : resultats) {
            if (!r.getCalcul().isComplet()) {
                continue; // semestre sans UE ou sans note : pas de bulletin
            }
            Bulletin b = new Bulletin();
            b.setEtudiant(r.getEtudiant());
            b.setClasse(classe);
            b.setAnneeAcademique(annee);
            b.setSession(session);
            b.setType(type);
            b.setSemestre(semestre);
            b.setMoyenneGenerale(r.getCalcul().getMoyenneGenerale());
            b.setCreditsValides(r.getCalcul().getCreditsValides());
            b.setCreditsTotal(r.getCalcul().getCreditsTotal());
            b.setMention(r.getCalcul().getMention());
            b.setDecision(r.getCalcul().getDecision());
            b.setRang(r.getRang());
            b.setEffectif(r.getEffectif());
            b.setValidePar(directeur);
            bulletinDao.save(b);
            notifications.demanderGenerationBulletin(b.getId());
        }
    }
}
