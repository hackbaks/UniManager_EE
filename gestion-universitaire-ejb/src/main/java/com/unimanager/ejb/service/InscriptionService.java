package com.unimanager.ejb.service;

import com.unimanager.ejb.config.ConfigurationSystem;
import com.unimanager.ejb.dao.*;
import com.unimanager.ejb.entity.*;
import com.unimanager.ejb.exception.BusinessException;
import com.unimanager.ejb.security.Roles;
import jakarta.annotation.security.RolesAllowed;
import jakarta.ejb.Stateless;
import jakarta.inject.Inject;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Inscriptions académiques : inscription / réinscription (en attente), validation,
 * changement de classe et historique.
 */
@Stateless
public class InscriptionService {

    @Inject
    private InscriptionDao inscriptionDao;
    @Inject
    private EtudiantDao etudiantDao;
    @Inject
    private ClasseDao classeDao;
    @Inject
    private NoteDao noteDao;
    @Inject
    private PaiementDao paiementDao;
    @Inject
    private BulletinDao bulletinDao;
    @Inject
    private ConfigurationSystem config;
    @Inject
    private AuditService audit;
    @Inject
    private IdentiteService identite;
    @Inject
    private NotificationService notifications;

    /** Enregistre une inscription ou réinscription ; elle doit ensuite être validée. */
    @RolesAllowed(Roles.SCOLARITE)
    public Inscription inscrire(Long etudiantId, Long classeId, TypeInscription type) {
        String annee = config.anneeAcademique();
        Etudiant etudiant = etudiantDao.require(etudiantId);
        Classe classe = classeDao.require(classeId);
        if (etudiant.isArchive()) {
            throw new BusinessException(etudiant.getNomComplet() + " est archivé(e)");
        }
        if (etudiant.getStatut() != StatutDossier.VALIDE) {
            throw new BusinessException(etudiant.getNomComplet() + " : le dossier doit être validé avant l'inscription");
        }
        if (inscriptionDao.findByEtudiantAnnee(etudiantId, annee).isPresent()) {
            throw new BusinessException(etudiant.getNomComplet() + " est déjà inscrit(e) pour " + annee);
        }
        boolean dejaInscritAvant = inscriptionDao.countByEtudiantAvantAnnee(etudiantId, annee) > 0;
        if (type == TypeInscription.INSCRIPTION && dejaInscritAvant) {
            throw new BusinessException(etudiant.getNomComplet() + " a déjà été inscrit(e) : utilisez la réinscription");
        }
        if (type == TypeInscription.REINSCRIPTION && !dejaInscritAvant) {
            throw new BusinessException(etudiant.getNomComplet() + " n'a aucune inscription antérieure : utilisez l'inscription");
        }
        Inscription i = new Inscription();
        i.setEtudiant(etudiant);
        i.setClasse(classe);
        i.setAnneeAcademique(annee);
        i.setType(type);
        i.setFraisTotal(config.fraisTotal(classe));
        i.setEnregistrePar(identite.login());
        inscriptionDao.save(i);
        audit.log("INSCRIPTION", "Inscription", i.getId(),
                etudiant.getMatricule() + " -> " + classe.getCode() + " (" + annee + ", " + type + ")");
        return i;
    }

    /** Valide l'inscription : l'étudiant rejoint la classe et reçoit une confirmation (email + interne). */
    @RolesAllowed(Roles.SCOLARITE)
    public Inscription valider(Long inscriptionId) {
        Inscription i = inscriptionDao.require(inscriptionId);
        if (i.getStatut() == StatutInscription.VALIDEE) {
            throw new BusinessException("Cette inscription est déjà validée");
        }
        i.setStatut(StatutInscription.VALIDEE);
        i.setDateValidation(LocalDateTime.now());
        i.setValidePar(identite.login());
        Etudiant e = i.getEtudiant();
        e.setClasse(i.getClasse());
        notifications.notifier(NotificationService.TYPE_INSCRIPTION,
                e.getUtilisateur() == null ? null : e.getUtilisateur().getLogin(), e.getEmail(),
                "UniManager — inscription confirmée " + i.getAnneeAcademique(),
                "Bonjour " + e.getNomComplet() + ",\n\nVotre inscription en " + i.getClasse().getLibelle() + " pour l'année "
                        + i.getAnneeAcademique() + " est confirmée.\nFrais à régler : " + i.getFraisTotal().toPlainString()
                        + " " + config.devise() + ".\n\n" + config.get(ConfigurationSystem.UNIVERSITE), null);
        audit.logChange("INSCRIPTION_VALIDEE", "Inscription", i.getId(),
                "Validation de l'inscription de " + e.getNomComplet(), StatutInscription.EN_ATTENTE.name(), StatutInscription.VALIDEE.name());
        config.invalidate("stats.");
        return i;
    }

    /**
     * Annule une inscription. Une inscription validée n'est annulable (avec un motif) que s'il n'existe encore
     * ni note, ni résultat, ni paiement pour l'étudiant cette année-là.
     */
    @RolesAllowed(Roles.SCOLARITE)
    public void annuler(Long inscriptionId, String motif) {
        Inscription i = inscriptionDao.require(inscriptionId);
        Etudiant e = i.getEtudiant();
        if (i.getStatut() == StatutInscription.VALIDEE) {
            if (motif == null || motif.isBlank()) {
                throw new BusinessException("Un motif est obligatoire pour annuler une inscription validée");
            }
            String annee = i.getAnneeAcademique();
            if (noteDao.existePourEtudiantAnnee(e.getId(), annee) || !bulletinDao.findByEtudiantAnnee(e.getId(), annee).isEmpty()) {
                throw new BusinessException("Annulation impossible : des notes ou résultats existent pour cette année");
            }
            if (!paiementDao.findByEtudiantAnneeAsc(e.getId(), annee).isEmpty()) {
                throw new BusinessException("Annulation impossible : des paiements actifs existent (annulez-les d'abord à la Comptabilité)");
            }
        }
        boolean validee = i.getStatut() == StatutInscription.VALIDEE;
        inscriptionDao.remove(i);
        if (validee) {
            // la classe courante redevient celle de la dernière inscription validée restante
            e.setClasse(inscriptionDao.findByEtudiant(e.getId()).stream()
                    .filter(x -> !x.getId().equals(i.getId()) && x.getStatut() == StatutInscription.VALIDEE)
                    .findFirst().map(Inscription::getClasse).orElse(null));
            config.invalidate("stats.");
        }
        audit.logChange("INSCRIPTION_ANNULEE", "Inscription", inscriptionId,
                "Annulation de l'inscription de " + e.getNomComplet() + " (" + i.getClasse().getCode() + ", " + i.getAnneeAcademique() + ")"
                        + (motif == null ? "" : " — " + motif), i.getStatut().name(), "annulée");
    }

    /** Changement de classe en cours d'année (impossible si des notes existent déjà). */
    @RolesAllowed(Roles.SCOLARITE)
    public Inscription changerClasse(Long inscriptionId, Long nouvelleClasseId, String motif) {
        Inscription i = inscriptionDao.require(inscriptionId);
        Classe nouvelle = classeDao.require(nouvelleClasseId);
        Classe ancienne = i.getClasse();
        if (ancienne.getId().equals(nouvelle.getId())) {
            throw new BusinessException("L'étudiant est déjà dans la classe " + ancienne.getCode());
        }
        Long etudiantId = i.getEtudiant().getId();
        boolean notes = noteDao.findByEtudiant(etudiantId).stream()
                .anyMatch(n -> n.getAnneeAcademique().equals(i.getAnneeAcademique()));
        if (notes || !bulletinDao.findByEtudiantAnnee(etudiantId, i.getAnneeAcademique()).isEmpty()) {
            throw new BusinessException("Changement de classe impossible : des notes ou résultats existent pour cette année");
        }
        HistoriqueInscription h = new HistoriqueInscription();
        h.setInscription(i);
        h.setAncienneClasse(ancienne);
        h.setNouvelleClasse(nouvelle);
        h.setMotif(motif);
        h.setEffectuePar(identite.login());
        inscriptionDao.saveHistorique(h);
        i.setClasse(nouvelle);
        i.setFraisTotal(config.fraisTotal(nouvelle));
        if (i.getStatut() == StatutInscription.VALIDEE) {
            i.getEtudiant().setClasse(nouvelle);
        }
        audit.logChange("CLASSE_CHANGEE", "Inscription", i.getId(),
                "Changement de classe de " + i.getEtudiant().getNomComplet(), ancienne.getCode(), nouvelle.getCode());
        config.invalidate("stats.");
        return i;
    }

    @RolesAllowed({Roles.SCOLARITE, Roles.ADMIN, Roles.DIRECTEUR, Roles.COMPTABLE})
    public List<Inscription> anneeCourante() {
        return inscriptionDao.findByAnnee(config.anneeAcademique());
    }

    @RolesAllowed({Roles.SCOLARITE, Roles.ADMIN, Roles.DIRECTEUR, Roles.COMPTABLE, Roles.ETUDIANT})
    public List<Inscription> parEtudiant(Long etudiantId) {
        identite.verifierAccesEtudiant(etudiantId);
        return inscriptionDao.findByEtudiant(etudiantId);
    }

    @RolesAllowed({Roles.SCOLARITE, Roles.ADMIN, Roles.DIRECTEUR, Roles.COMPTABLE, Roles.ETUDIANT})
    public List<HistoriqueInscription> changementsDeClasse(Long etudiantId) {
        identite.verifierAccesEtudiant(etudiantId);
        return inscriptionDao.historiqueEtudiant(etudiantId);
    }
}
