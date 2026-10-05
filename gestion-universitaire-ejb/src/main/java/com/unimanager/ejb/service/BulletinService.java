package com.unimanager.ejb.service;

import com.unimanager.ejb.config.ConfigurationSystem;
import com.unimanager.ejb.dao.BulletinDao;
import com.unimanager.ejb.dto.ResultatEtudiant;
import com.unimanager.ejb.entity.Bulletin;
import com.unimanager.ejb.entity.BulletinPdf;
import com.unimanager.ejb.entity.SessionNote;
import com.unimanager.ejb.security.Roles;
import jakarta.annotation.security.RolesAllowed;
import jakarta.ejb.Stateless;
import jakarta.inject.Inject;

import java.time.LocalDateTime;
import java.util.List;

/** Consultation des résultats et téléchargement des bulletins. */
@Stateless
public class BulletinService {

    @Inject
    private BulletinDao bulletinDao;
    @Inject
    private IdentiteService identite;
    @Inject
    private CalculMoyenneService calcul;
    @Inject
    private ReportService reports;
    @Inject
    private ConfigurationSystem config;

    @RolesAllowed(Roles.ETUDIANT)
    public List<Bulletin> mesBulletins() {
        return bulletinDao.findByEtudiant(identite.etudiantCourant().getId());
    }

    /**
     * Détail des résultats de l'année courante, uniquement une fois validés par le Directeur des Études
     * (session de rattrapage si elle a été validée, sinon session normale).
     */
    @RolesAllowed(Roles.ETUDIANT)
    public ResultatEtudiant monResultatCourant() {
        Long id = identite.etudiantCourant().getId();
        String annee = config.anneeAcademique();
        SessionNote session = bulletinDao.existsPourSession(id, annee, SessionNote.RATTRAPAGE)
                ? SessionNote.RATTRAPAGE : SessionNote.NORMALE;
        if (!bulletinDao.existsPourSession(id, annee, session)) {
            throw new com.unimanager.ejb.exception.BusinessException(
                    "Vos résultats " + annee + " n'ont pas encore été validés par le Directeur des Études.");
        }
        return calcul.pourEtudiant(id, annee, session, 0);
    }

    @RolesAllowed({Roles.ETUDIANT, Roles.DIRECTEUR, Roles.SCOLARITE, Roles.ADMIN})
    public List<Bulletin> parEtudiant(Long etudiantId) {
        identite.verifierAccesEtudiant(etudiantId);
        return bulletinDao.findByEtudiant(etudiantId);
    }

    @RolesAllowed({Roles.ETUDIANT, Roles.DIRECTEUR, Roles.SCOLARITE, Roles.ADMIN})
    public Bulletin trouver(Long id) {
        Bulletin b = bulletinDao.require(id);
        identite.verifierAccesEtudiant(b.getEtudiant().getId());
        return b;
    }

    /** PDF stocké ; généré à la demande si le MDB ne l'a pas encore produit. */
    @RolesAllowed({Roles.ETUDIANT, Roles.DIRECTEUR, Roles.SCOLARITE, Roles.ADMIN})
    public byte[] pdf(Long id) {
        Bulletin b = trouver(id);
        return bulletinDao.findPdf(b.getId()).map(BulletinPdf::getContenu).orElseGet(() -> {
            byte[] contenu = reports.bulletinPdf(b.getId());
            BulletinPdf p = new BulletinPdf();
            p.setBulletin(b);
            p.setContenu(contenu);
            bulletinDao.savePdf(p);
            b.setPdfGenereLe(LocalDateTime.now());
            return contenu;
        });
    }

    /** Tous les bulletins (annuels et semestriels) d'une classe pour la session, dans une archive ZIP. */
    @RolesAllowed({Roles.DIRECTEUR, Roles.SCOLARITE})
    public byte[] archiveClasse(Long classeId, SessionNote session) {
        String annee = config.anneeAcademique();
        List<Bulletin> bulletins = bulletinDao.findBulletinsClasse(classeId, annee, session);
        if (bulletins.isEmpty()) {
            throw new com.unimanager.ejb.exception.BusinessException("Aucun bulletin validé pour cette classe et cette session");
        }
        java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
        try (java.util.zip.ZipOutputStream zip = new java.util.zip.ZipOutputStream(out)) {
            for (Bulletin b : bulletins) {
                String nom = b.getEtudiant().getMatricule() + "_" + b.getEtudiant().getNom().replaceAll("[^A-Za-z0-9]", "")
                        + (b.getType() == com.unimanager.ejb.entity.TypeBulletin.ANNUEL ? "_annuel" : "_S" + b.getSemestre()) + ".pdf";
                zip.putNextEntry(new java.util.zip.ZipEntry(nom));
                zip.write(pdf(b.getId()));
                zip.closeEntry();
            }
        } catch (java.io.IOException e) {
            throw new IllegalStateException("Archive impossible", e);
        }
        return out.toByteArray();
    }

    @RolesAllowed({Roles.ETUDIANT, Roles.DIRECTEUR, Roles.SCOLARITE, Roles.ADMIN})
    public byte[] relevePdf(Long id) {
        return reports.relevePdf(trouver(id).getId());
    }
}
