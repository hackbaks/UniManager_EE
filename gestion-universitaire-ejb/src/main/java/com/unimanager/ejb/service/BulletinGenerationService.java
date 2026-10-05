package com.unimanager.ejb.service;

import com.unimanager.ejb.config.ConfigurationSystem;
import com.unimanager.ejb.dao.BulletinDao;
import com.unimanager.ejb.entity.Bulletin;
import com.unimanager.ejb.entity.BulletinPdf;
import com.unimanager.ejb.entity.TypeBulletin;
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
    @Inject
    private NotificationInterneService internes;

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

        // Email + notification interne pour le bulletin annuel (les semestriels sont téléchargeables dans l'application)
        if (b.getType() == TypeBulletin.ANNUEL) {
            boolean envoye = mail.envoyer(b.getEtudiant().getEmail(),
                    "UniManager — votre bulletin " + b.getAnneeAcademique(),
                    "Bonjour " + b.getEtudiant().getNomComplet() + ",\n\nVotre bulletin annuel " + b.getAnneeAcademique()
                            + " (" + b.getSession().getLibelle().toLowerCase() + ") est disponible.\nMoyenne générale : "
                            + b.getMoyenneGenerale() + " / 20 — " + b.getDecision().getLibelle() + " (" + b.getMention()
                            + ").\nVotre bulletin est joint à ce message.\n\n" + config.get(ConfigurationSystem.UNIVERSITE),
                    "bulletin-" + b.getEtudiant().getMatricule() + "-" + b.getAnneeAcademique() + ".pdf", contenu);
            b.setEmailEnvoye(envoye);
            if (b.getEtudiant().getUtilisateur() != null) {
                internes.creer(b.getEtudiant().getUtilisateur().getLogin(), "Votre bulletin " + b.getAnneeAcademique() + " est disponible",
                        "Moyenne " + b.getMoyenneGenerale() + "/20 — " + b.getDecision().getLibelle()
                                + ". Téléchargez-le depuis « Mes résultats ».");
            }
        }
        audit.logAs("systeme", "BULLETIN_GENERE", "Bulletin", bulletinId,
                b.getEtudiant().getMatricule() + " " + b.getType() + (b.getSemestre() > 0 ? " S" + b.getSemestre() : "")
                        + " email=" + (b.isEmailEnvoye() ? "envoyé" : "non envoyé"));
    }
}
