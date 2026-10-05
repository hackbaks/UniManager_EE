package com.unimanager.ejb.service;

import com.unimanager.ejb.config.ConfigurationSystem;
import com.unimanager.ejb.dao.BulletinDao;
import com.unimanager.ejb.entity.Bulletin;
import com.unimanager.ejb.entity.BulletinPdf;
import jakarta.annotation.security.PermitAll;
import jakarta.ejb.Stateless;
import jakarta.inject.Inject;

import java.time.LocalDateTime;

/**
 * Traitement asynchrone d'un bulletin validé : génération du PDF, stockage, envoi par email.
 * Appelé uniquement par BulletinGeneratorMDB (aucun utilisateur connecté, d'où @PermitAll) ;
 * idempotent pour supporter la redistribution des messages JMS.
 */
@Stateless
@PermitAll
public class BulletinGenerationService {

    @Inject
    private BulletinDao bulletinDao;
    @Inject
    private ReportService reports;
    @Inject
    private MailService mail;
    @Inject
    private AuditService audit;
    @Inject
    private ConfigurationSystem config;

    public void traiter(Long bulletinId) {
        Bulletin b = bulletinDao.require(bulletinId);
        byte[] contenu = reports.bulletinPdf(bulletinId);

        BulletinPdf pdf = bulletinDao.findPdf(bulletinId).orElseGet(() -> {
            BulletinPdf p = new BulletinPdf();
            p.setBulletin(b);
            return p;
        });
        pdf.setContenu(contenu);
        bulletinDao.savePdf(pdf);
        b.setPdfGenereLe(LocalDateTime.now());

        boolean envoye = mail.envoyer(b.getEtudiant().getEmail(),
                "UniManager — votre bulletin " + b.getAnneeAcademique(),
                "Bonjour " + b.getEtudiant().getNomComplet() + ",\n\nVos résultats " + b.getAnneeAcademique()
                        + " sont disponibles.\nMoyenne générale : " + b.getMoyenneGenerale() + " / 20 — "
                        + b.getDecision() + " (" + b.getMention() + ").\nVotre bulletin est joint à ce message.\n\n"
                        + config.get(ConfigurationSystem.UNIVERSITE),
                "bulletin-" + b.getEtudiant().getMatricule() + "-" + b.getAnneeAcademique() + ".pdf", contenu);
        b.setEmailEnvoye(envoye);
        audit.logAs("systeme", "BULLETIN_GENERE", "Bulletin", bulletinId,
                b.getEtudiant().getMatricule() + " email=" + (envoye ? "envoyé" : "non envoyé"));
    }
}
