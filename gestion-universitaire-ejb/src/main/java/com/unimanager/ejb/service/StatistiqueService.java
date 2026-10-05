package com.unimanager.ejb.service;

import com.unimanager.ejb.config.ConfigurationSystem;
import com.unimanager.ejb.dao.BulletinDao;
import com.unimanager.ejb.dao.EtudiantDao;
import com.unimanager.ejb.dao.InscriptionDao;
import com.unimanager.ejb.dao.PaiementDao;
import com.unimanager.ejb.dto.Statistiques;
import com.unimanager.ejb.entity.Decision;
import com.unimanager.ejb.entity.StatutDossier;
import com.unimanager.ejb.security.Roles;
import jakarta.annotation.security.RolesAllowed;
import jakarta.ejb.Stateless;
import jakarta.inject.Inject;

/** Dashboard statistiques, servi par le cache du Singleton (60 s) pour limiter les accès BD. */
@Stateless
public class StatistiqueService {

    private static final long TTL_SECONDES = 60;

    @Inject
    private EtudiantDao etudiantDao;
    @Inject
    private InscriptionDao inscriptionDao;
    @Inject
    private PaiementDao paiementDao;
    @Inject
    private BulletinDao bulletinDao;
    @Inject
    private ConfigurationSystem config;

    @RolesAllowed({Roles.ADMIN, Roles.DIRECTEUR, Roles.COMPTABLE, Roles.SCOLARITE})
    public Statistiques tableauDeBord() {
        String annee = config.anneeAcademique();
        return config.cached("stats.dashboard." + annee, TTL_SECONDES, () -> calculer(annee));
    }

    private Statistiques calculer(String annee) {
        long bulletins = bulletinDao.countByAnnee(annee);
        long admis = bulletinDao.countByAnneeDecision(annee, Decision.ADMIS);
        double taux = bulletins == 0 ? 0 : Math.round(admis * 10000.0 / bulletins) / 100.0;
        return new Statistiques(annee, etudiantDao.count(), inscriptionDao.countByAnnee(annee),
                etudiantDao.countByStatut(StatutDossier.EN_ATTENTE), bulletins, admis, taux,
                paiementDao.sumByAnnee(annee), inscriptionDao.sumFraisByAnnee(annee));
    }
}
