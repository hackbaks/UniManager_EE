package com.unimanager.ejb.service;

import com.unimanager.ejb.calcul.MoyenneCalculator;
import com.unimanager.ejb.calcul.Reussite;
import com.unimanager.ejb.config.ConfigurationSystem;
import com.unimanager.ejb.dao.*;
import com.unimanager.ejb.entity.*;
import com.unimanager.ejb.exception.BusinessException;
import com.unimanager.ejb.security.Roles;
import jakarta.annotation.security.RolesAllowed;
import jakarta.ejb.Stateless;
import jakarta.inject.Inject;
import lombok.Value;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Clôture de l'année académique (Directeur des Études) : les étudiants admis sont pré-inscrits (en attente de
 * validation par le Service Inscription) dans la classe suivante, les redoublants dans leur classe, les « admis
 * avec dette » conservent leurs UE à rattraper, puis la nouvelle année devient l'année courante.
 */
@Stateless
@RolesAllowed(Roles.DIRECTEUR)
public class AnneeService {

    @Value
    public static class LigneApercu {
        Classe classe;
        long effectif;
        boolean resultatsValides;
        long admis;
        long redoublants;
        long ajournes;
        /** null : fin de cycle (aucune classe suivante définie) */
        Classe classeSuivante;
    }

    @Value
    public static class Apercu {
        String anneeCourante;
        String anneeProposee;
        List<LigneApercu> lignes;
        /** raisons empêchant la clôture */
        List<String> blocages;

        public boolean isPret() {
            return blocages.isEmpty();
        }
    }

    @Value
    public static class Resultat {
        int preInscrits;
        int redoublants;
        int dettes;
        int finDeCycle;
        int ajournes;
    }

    @Inject
    private InscriptionDao inscriptionDao;
    @Inject
    private BulletinDao bulletinDao;
    @Inject
    private ClasseDao classeDao;
    @Inject
    private UEDao ueDao;
    @Inject
    private DetteDao detteDao;
    @Inject
    private CalculMoyenneService calcul;
    @Inject
    private ConfigurationSystem config;
    @Inject
    private AuditService audit;
    @Inject
    private NotificationInterneService internes;

    /** Situation de chaque classe et conditions de clôture. */
    public Apercu apercu() {
        String annee = config.anneeAcademique();
        Map<Long, Long> effectifs = inscriptionDao.effectifsParClasse(annee);
        List<LigneApercu> lignes = new ArrayList<>();
        List<String> blocages = new ArrayList<>();
        for (Classe c : classeDao.findAllOrdered()) {
            long effectif = effectifs.getOrDefault(c.getId(), 0L);
            if (effectif == 0) continue;
            boolean valide = bulletinDao.classeValidee(c.getId(), annee, SessionNote.NORMALE);
            long admis = 0, redoublants = 0, ajournes = 0;
            if (valide) {
                List<Bulletin> annuels = new ArrayList<>(bulletinDao.findAnnuelsClasse(c.getId(), annee, SessionNote.NORMALE));
                annuels.addAll(bulletinDao.findAnnuelsClasse(c.getId(), annee, SessionNote.RATTRAPAGE));
                for (Bulletin b : Reussite.retenus(annuels)) {
                    switch (b.getDecision()) {
                        case ADMIS, ADMIS_AVEC_DETTE -> admis++;
                        case REDOUBLE -> redoublants++;
                        default -> ajournes++;
                    }
                }
            } else {
                blocages.add("La classe " + c.getCode() + " n'a pas de résultats validés pour " + annee);
            }
            lignes.add(new LigneApercu(c, effectif, valide, admis, redoublants, ajournes, c.getClasseSuivante()));
        }
        if (lignes.isEmpty()) {
            blocages.add("Aucune inscription validée pour " + annee + " : rien à clôturer");
        }
        return new Apercu(annee, anneeSuivante(annee), lignes, blocages);
    }

    /** « 2026-2027 » -> « 2027-2028 » */
    static String anneeSuivante(String annee) {
        int debut = Integer.parseInt(annee.substring(0, 4));
        return (debut + 1) + "-" + (debut + 2);
    }

    public Resultat cloturer(String nouvelleAnnee) {
        String annee = config.anneeAcademique();
        Apercu apercu = apercu();
        if (!apercu.isPret()) {
            throw new BusinessException("Clôture impossible : " + String.join(" ; ", apercu.getBlocages()));
        }
        if (nouvelleAnnee == null || !nouvelleAnnee.matches("\\d{4}-\\d{4}")
                || Integer.parseInt(nouvelleAnnee.substring(0, 4)) <= Integer.parseInt(annee.substring(0, 4))
                || Integer.parseInt(nouvelleAnnee.substring(5)) != Integer.parseInt(nouvelleAnnee.substring(0, 4)) + 1) {
            throw new BusinessException("La nouvelle année doit être postérieure à " + annee + " (forme 2027-2028)");
        }
        int preInscrits = 0, redoublants = 0, dettes = 0, finDeCycle = 0, ajournes = 0;
        for (LigneApercu ligne : apercu.getLignes()) {
            Classe classe = ligne.getClasse();
            List<Bulletin> annuels = new ArrayList<>(bulletinDao.findAnnuelsClasse(classe.getId(), annee, SessionNote.NORMALE));
            annuels.addAll(bulletinDao.findAnnuelsClasse(classe.getId(), annee, SessionNote.RATTRAPAGE));
            for (Bulletin b : Reussite.retenus(annuels)) {
                Etudiant e = b.getEtudiant();
                Classe cible = null;
                switch (b.getDecision()) {
                    case ADMIS, ADMIS_AVEC_DETTE -> {
                        cible = classe.getClasseSuivante();
                        if (cible == null) finDeCycle++;
                    }
                    case REDOUBLE -> {
                        cible = classe;
                        redoublants++;
                    }
                    default -> ajournes++;
                }
                if (b.getDecision() == Decision.ADMIS_AVEC_DETTE) {
                    dettes += enregistrerDettes(b, annee);
                }
                if (cible != null && inscriptionDao.findByEtudiantAnnee(e.getId(), nouvelleAnnee).isEmpty() && !e.isArchive()) {
                    Inscription i = new Inscription();
                    i.setEtudiant(e);
                    i.setClasse(cible);
                    i.setAnneeAcademique(nouvelleAnnee);
                    i.setType(TypeInscription.REINSCRIPTION);
                    i.setFraisTotal(config.fraisTotal(cible));
                    i.setEnregistrePar("cloture-annee");
                    inscriptionDao.save(i);
                    preInscrits++;
                    if (e.getUtilisateur() != null) {
                        internes.creer(e.getUtilisateur().getLogin(), "Pré-inscription " + nouvelleAnnee,
                                "Suite à vos résultats (" + b.getDecision().getLibelle() + "), vous êtes pré-inscrit(e) en "
                                        + cible.getLibelle() + ". Le Service Inscription va confirmer votre inscription.");
                    }
                }
            }
        }
        config.ouvrirAnnee(nouvelleAnnee);
        audit.logChange("ANNEE_CLOTUREE", "ParametreSysteme", "annee.academique",
                "Clôture de " + annee + " : " + preInscrits + " pré-inscription(s), " + redoublants + " redoublant(s), "
                        + dettes + " dette(s), " + finDeCycle + " fin de cycle, " + ajournes + " ajourné(s)", annee, nouvelleAnnee);
        return new Resultat(preInscrits, redoublants, dettes, finDeCycle, ajournes);
    }

    /** Une dette par UE non validée d'un étudiant admis avec dette. */
    private int enregistrerDettes(Bulletin b, String annee) {
        int n = 0;
        for (MoyenneCalculator.UeResultat ue : calcul.pourEtudiant(b.getEtudiant().getId(), annee, b.getSession(), 0).getCalcul().getUes()) {
            if (ue.isValidee()) continue;
            UE entite = ueDao.findByCode(ue.getCode()).orElse(null);
            if (entite != null && !detteDao.existe(b.getEtudiant().getId(), entite.getId(), annee)) {
                DetteUE d = new DetteUE();
                d.setEtudiant(b.getEtudiant());
                d.setUe(entite);
                d.setAnneeOrigine(annee);
                detteDao.save(d);
                n++;
            }
        }
        return n;
    }
}
