package com.unimanager.ejb.service;

import com.unimanager.ejb.config.ConfigurationSystem;
import com.unimanager.ejb.dao.BulletinDao;
import com.unimanager.ejb.dao.ClasseDao;
import com.unimanager.ejb.dto.ResultatEtudiant;
import com.unimanager.ejb.entity.Bulletin;
import com.unimanager.ejb.entity.Classe;
import com.unimanager.ejb.exception.BusinessException;
import com.unimanager.ejb.security.Roles;
import jakarta.annotation.security.RolesAllowed;
import jakarta.ejb.Stateless;
import jakarta.inject.Inject;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Délibérations automatiques et validation des résultats (Directeur des Études).
 * La validation persiste les bulletins puis publie un message JMS par bulletin :
 * le MDB génère le PDF et envoie l'email de façon asynchrone.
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
    private ConfigurationSystem config;
    @Inject
    private NotificationService notifications;
    @Inject
    private AuditService audit;
    @Inject
    private IdentiteService identite;

    /** Simulation de délibération (non persistée). */
    public List<ResultatEtudiant> deliberer(Long classeId) {
        classeDao.require(classeId);
        return calcul.pourClasse(classeId, config.anneeAcademique());
    }

    public boolean estValide(Long classeId) {
        return !bulletinDao.findByClasseAnnee(classeId, config.anneeAcademique()).isEmpty();
    }

    /** @return nombre de bulletins validés */
    public int valider(Long classeId) {
        Classe classe = classeDao.require(classeId);
        String annee = config.anneeAcademique();
        if (estValide(classeId)) {
            throw new BusinessException("Les résultats de " + classe.getCode() + " sont déjà validés pour " + annee);
        }
        List<ResultatEtudiant> resultats = calcul.pourClasse(classeId, annee);
        if (resultats.isEmpty()) {
            throw new BusinessException("Aucun étudiant inscrit dans " + classe.getCode() + " pour " + annee);
        }
        List<String> incomplets = resultats.stream().filter(r -> !r.getCalcul().isComplet())
                .map(r -> r.getEtudiant().getMatricule()).collect(Collectors.toList());
        if (!incomplets.isEmpty()) {
            throw new BusinessException("Validation impossible : notes manquantes pour " + incomplets.size()
                    + " étudiant(s) (" + String.join(", ", incomplets) + ")");
        }
        String directeur = identite.login();
        for (ResultatEtudiant r : resultats) {
            Bulletin b = new Bulletin();
            b.setEtudiant(r.getEtudiant());
            b.setClasse(classe);
            b.setAnneeAcademique(annee);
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
        audit.log("RESULTATS_VALIDES", "Classe", classeId, classe.getCode() + " " + annee + " : " + resultats.size() + " bulletins");
        config.invalidate("stats.");
        return resultats.size();
    }
}
