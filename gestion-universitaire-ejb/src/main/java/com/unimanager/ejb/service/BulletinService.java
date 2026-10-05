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

    @RolesAllowed({Roles.ETUDIANT, Roles.DIRECTEUR, Roles.SCOLARITE, Roles.ADMIN})
    public byte[] relevePdf(Long id) {
        return reports.relevePdf(trouver(id).getId());
    }
}
