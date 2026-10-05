package com.unimanager.ejb.service;

import com.unimanager.ejb.config.ConfigurationSystem;
import com.unimanager.ejb.dao.EtudiantDao;
import com.unimanager.ejb.dao.InscriptionDao;
import com.unimanager.ejb.dao.PaiementDao;
import com.unimanager.ejb.entity.*;
import com.unimanager.ejb.exception.BusinessException;
import com.unimanager.ejb.security.Roles;
import jakarta.annotation.security.RolesAllowed;
import jakarta.ejb.Stateless;
import jakarta.inject.Inject;
import lombok.Value;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/** Encaissements et historique des paiements (Comptabilité). */
@Stateless
public class PaiementService {

    private static final SecureRandom RANDOM = new SecureRandom();

    @Value
    public static class Solde {
        BigDecimal du;
        BigDecimal paye;
        BigDecimal reste;
    }

    /** Ligne de l'échéancier : un versement, le cumul payé et le reste dû après ce versement. */
    @Value
    public static class Versement {
        Paiement paiement;
        BigDecimal cumul;
        BigDecimal reste;
    }

    @Inject
    private PaiementDao paiementDao;
    @Inject
    private EtudiantDao etudiantDao;
    @Inject
    private InscriptionDao inscriptionDao;
    @Inject
    private ConfigurationSystem config;
    @Inject
    private AuditService audit;
    @Inject
    private IdentiteService identite;
    @Inject
    private NotificationService notifications;
    @Inject
    private ReportService reports;

    @RolesAllowed(Roles.COMPTABLE)
    public Paiement enregistrer(Long etudiantId, BigDecimal montant, MotifPaiement motif, ModePaiement mode) {
        if (montant == null || montant.signum() <= 0) {
            throw new BusinessException("Le montant doit être strictement positif");
        }
        if (motif == null || mode == null) {
            throw new BusinessException("Motif et mode de paiement obligatoires");
        }
        Etudiant etudiant = etudiantDao.require(etudiantId);
        if (etudiant.getStatut() != StatutDossier.VALIDE) {
            throw new BusinessException("Le dossier de l'étudiant n'est pas validé");
        }
        String annee = config.anneeAcademique();
        Solde avant = calculerSolde(etudiantId, annee);
        if (avant.getDu().signum() > 0 && montant.compareTo(avant.getReste()) > 0) {
            throw new BusinessException("Le montant (" + montant + ") dépasse le solde restant (" + avant.getReste() + " " + config.devise() + ")");
        }
        Paiement p = new Paiement();
        p.setEtudiant(etudiant);
        p.setAnneeAcademique(annee);
        p.setMontant(montant.setScale(2, java.math.RoundingMode.HALF_UP));
        p.setMotif(motif);
        p.setMode(mode);
        p.setEnregistrePar(identite.login());
        p.setReference(genererReference());
        p.setTranche(paiementDao.countByEtudiantAnnee(etudiantId, annee) + 1);
        paiementDao.save(p);

        Solde apres = calculerSolde(etudiantId, annee);
        notifications.notifier(NotificationService.TYPE_RECU_PAIEMENT,
                etudiant.getUtilisateur() == null ? null : etudiant.getUtilisateur().getLogin(), etudiant.getEmail(),
                "UniManager — reçu de paiement " + p.getReference(),
                "Bonjour " + etudiant.getNomComplet() + ",\n\nNous avons bien reçu votre versement n°" + p.getTranche()
                        + " de " + p.getMontant() + " " + config.devise() + " (" + motif + ").\nReste à payer : "
                        + apres.getReste() + " " + config.devise() + "\nRéférence : " + p.getReference()
                        + "\nVotre reçu est joint à ce message.\n\nLa Comptabilité", p.getId());
        audit.log("PAIEMENT_ENREGISTRE", "Paiement", p.getId(),
                p.getReference() + " " + p.getMontant() + " " + config.devise() + " pour " + etudiant.getMatricule());
        config.invalidate("stats.");
        return p;
    }

    @RolesAllowed({Roles.COMPTABLE, Roles.ADMIN, Roles.DIRECTEUR, Roles.ETUDIANT})
    public List<Paiement> historique(Long etudiantId) {
        identite.verifierAccesEtudiant(etudiantId);
        return paiementDao.findByEtudiant(etudiantId);
    }

    /** Échéancier de l'année courante : versements successifs, cumul et reste (ex. 500 000 - 200 000 - 150 000 = 150 000). */
    @RolesAllowed({Roles.COMPTABLE, Roles.ADMIN, Roles.DIRECTEUR, Roles.ETUDIANT})
    public List<Versement> echeancier(Long etudiantId) {
        identite.verifierAccesEtudiant(etudiantId);
        String annee = config.anneeAcademique();
        BigDecimal du = calculerSolde(etudiantId, annee).getDu();
        BigDecimal cumul = BigDecimal.ZERO;
        List<Versement> lignes = new java.util.ArrayList<>();
        for (Paiement p : paiementDao.findByEtudiantAnneeAsc(etudiantId, annee)) {
            cumul = cumul.add(p.getMontant());
            lignes.add(new Versement(p, cumul, du.subtract(cumul).max(BigDecimal.ZERO)));
        }
        return lignes;
    }

    @RolesAllowed({Roles.COMPTABLE, Roles.ADMIN})
    public List<Paiement> recents(int max) {
        return paiementDao.findRecents(max);
    }

    @RolesAllowed({Roles.COMPTABLE, Roles.ADMIN, Roles.DIRECTEUR, Roles.ETUDIANT})
    public Paiement trouver(Long id) {
        Paiement p = paiementDao.require(id);
        identite.verifierAccesEtudiant(p.getEtudiant().getId());
        return p;
    }

    @RolesAllowed({Roles.COMPTABLE, Roles.ADMIN, Roles.DIRECTEUR, Roles.ETUDIANT})
    public Solde solde(Long etudiantId) {
        identite.verifierAccesEtudiant(etudiantId);
        return calculerSolde(etudiantId, config.anneeAcademique());
    }

    @RolesAllowed({Roles.COMPTABLE, Roles.ADMIN, Roles.DIRECTEUR, Roles.ETUDIANT})
    public byte[] recuPdf(Long paiementId) {
        trouver(paiementId); // contrôle d'accès
        return reports.recuPdf(paiementId);
    }

    private Solde calculerSolde(Long etudiantId, String annee) {
        BigDecimal du = inscriptionDao.findByEtudiantAnnee(etudiantId, annee)
                .map(Inscription::getFraisTotal).orElse(BigDecimal.ZERO);
        BigDecimal paye = paiementDao.sumByEtudiantAnnee(etudiantId, annee);
        return new Solde(du, paye, du.subtract(paye).max(BigDecimal.ZERO));
    }

    private String genererReference() {
        String ref;
        do {
            ref = "REC-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd")) + "-"
                    + String.format("%06d", RANDOM.nextInt(1_000_000));
        } while (paiementDao.findByReference(ref).isPresent());
        return ref;
    }
}
