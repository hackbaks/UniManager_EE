package com.unimanager.ejb.service;

import com.unimanager.ejb.calcul.Reussite;
import com.unimanager.ejb.config.ConfigurationSystem;
import com.unimanager.ejb.dao.*;
import com.unimanager.ejb.dto.StatsAdmin;
import com.unimanager.ejb.dto.StatsComptabilite;
import com.unimanager.ejb.dto.StatsDirection;
import com.unimanager.ejb.entity.Bulletin;
import com.unimanager.ejb.entity.Inscription;
import com.unimanager.ejb.entity.Paiement;
import com.unimanager.ejb.security.Roles;
import jakarta.annotation.security.RolesAllowed;
import jakarta.ejb.Stateless;
import jakarta.inject.Inject;

import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/** Tableaux de bord par profil, servis par le cache du Singleton (60 s) pour limiter les accès BD. */
@Stateless
public class StatistiqueService {

    private static final long TTL_SECONDES = 60;
    private static final DateTimeFormatter MOIS = DateTimeFormatter.ofPattern("yyyy-MM");

    @Inject
    private EtudiantDao etudiantDao;
    @Inject
    private EnseignantDao enseignantDao;
    @Inject
    private UtilisateurDao utilisateurDao;
    @Inject
    private InscriptionDao inscriptionDao;
    @Inject
    private PaiementDao paiementDao;
    @Inject
    private BulletinDao bulletinDao;
    @Inject
    private ConfigurationSystem config;

    @RolesAllowed(Roles.ADMIN)
    public StatsAdmin tableauAdmin() {
        String annee = config.anneeAcademique();
        return config.cached("stats.admin." + annee, TTL_SECONDES, () -> new StatsAdmin(annee,
                etudiantDao.countActifs(), enseignantDao.count(), utilisateurDao.count(),
                inscriptionDao.countByAnnee(annee), inscriptionDao.countEnAttente(annee)));
    }

    @RolesAllowed({Roles.COMPTABLE, Roles.ADMIN})
    public StatsComptabilite tableauComptabilite() {
        String annee = config.anneeAcademique();
        return config.cached("stats.compta." + annee, TTL_SECONDES, () -> calculerCompta(annee));
    }

    @RolesAllowed({Roles.DIRECTEUR, Roles.ADMIN})
    public StatsDirection tableauDirection() {
        String annee = config.anneeAcademique();
        return config.cached("stats.direction." + annee, TTL_SECONDES, () -> calculerDirection(annee));
    }

    private StatsComptabilite calculerCompta(String annee) {
        List<Paiement> paiements = paiementDao.findByAnnee(annee);
        BigDecimal encaisse = BigDecimal.ZERO;
        Map<String, BigDecimal> parMois = new TreeMap<>();
        Map<String, BigDecimal> parMotif = new TreeMap<>();
        Map<Long, BigDecimal> payeParEtudiant = new HashMap<>();
        for (Paiement p : paiements) {
            encaisse = encaisse.add(p.getMontant());
            parMois.merge(p.getDatePaiement().format(MOIS), p.getMontant(), BigDecimal::add);
            parMotif.merge(p.getMotif().name(), p.getMontant(), BigDecimal::add);
            payeParEtudiant.merge(p.getEtudiant().getId(), p.getMontant(), BigDecimal::add);
        }
        BigDecimal attendu = BigDecimal.ZERO;
        long debiteurs = 0;
        for (Inscription i : inscriptionDao.findByAnneeValidees(annee)) {
            attendu = attendu.add(i.getFraisTotal());
            BigDecimal paye = payeParEtudiant.getOrDefault(i.getEtudiant().getId(), BigDecimal.ZERO);
            if (i.getFraisTotal().compareTo(paye) > 0) {
                debiteurs++;
            }
        }
        BigDecimal reste = attendu.subtract(encaisse).max(BigDecimal.ZERO);
        return new StatsComptabilite(annee, encaisse, attendu, reste, debiteurs, paiements.size(), parMois, parMotif);
    }

    private StatsDirection calculerDirection(String annee) {
        List<Bulletin> retenus = Reussite.retenus(bulletinDao.findAnnuelsAnnee(annee));
        Reussite.Stat global = Reussite.global(retenus);
        List<Reussite.Stat> filieres = new ArrayList<>(Reussite.parGroupe(retenus, b -> b.getClasse().getFiliere().getLibelle()));
        filieres.sort(Comparator.comparingDouble(Reussite.Stat::getTaux).reversed().thenComparing(Reussite.Stat::getLibelle));
        Map<String, Long> parNiveau = inscriptionDao.findByAnneeValidees(annee).stream()
                .collect(Collectors.groupingBy(i -> i.getClasse().getNiveau().getLibelle(), TreeMap::new, Collectors.counting()));
        return new StatsDirection(annee, global.getTotal(), global.getReussites(), global.getTaux(), filieres, parNiveau);
    }
}
