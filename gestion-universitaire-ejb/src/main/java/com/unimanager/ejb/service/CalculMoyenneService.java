package com.unimanager.ejb.service;

import com.unimanager.ejb.calcul.MoyenneCalculator;
import com.unimanager.ejb.calcul.MoyenneCalculator.MatiereInput;
import com.unimanager.ejb.calcul.MoyenneCalculator.Resultat;
import com.unimanager.ejb.calcul.MoyenneCalculator.UeInput;
import com.unimanager.ejb.config.ConfigurationSystem;
import com.unimanager.ejb.dao.InscriptionDao;
import com.unimanager.ejb.dao.MatiereDao;
import com.unimanager.ejb.dao.NoteDao;
import com.unimanager.ejb.dao.UEDao;
import com.unimanager.ejb.dto.ResultatEtudiant;
import com.unimanager.ejb.entity.*;
import com.unimanager.ejb.exception.BusinessException;
import jakarta.annotation.security.PermitAll;
import jakarta.ejb.Stateless;
import jakarta.inject.Inject;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Calcul automatique des moyennes d'une classe. Bean interne (les contrôles d'accès sont faits
 * par les services appelants : DeliberationService, ResultatService, BulletinService).
 */
@Stateless
@PermitAll
public class CalculMoyenneService {

    @Inject
    private InscriptionDao inscriptionDao;
    @Inject
    private UEDao ueDao;
    @Inject
    private MatiereDao matiereDao;
    @Inject
    private NoteDao noteDao;
    @Inject
    private ConfigurationSystem config;

    /** Résultats annuels de la session normale. */
    public List<ResultatEtudiant> pourClasse(Long classeId, String annee) {
        return pourClasse(classeId, annee, SessionNote.NORMALE, 0);
    }

    /**
     * Calcule les résultats de tous les étudiants inscrits (inscription validée) d'une classe.
     *
     * @param session  NORMALE : notes de la session normale ; RATTRAPAGE : meilleure note entre normale et rattrapage
     * @param semestre 0 = année complète, sinon uniquement les UE du semestre donné
     */
    public List<ResultatEtudiant> pourClasse(Long classeId, String annee, SessionNote session, int semestre) {
        List<UE> ues = ueDao.findByClasse(classeId).stream()
                .filter(u -> semestre == 0 || u.getSemestre() == semestre).collect(Collectors.toList());
        Map<Long, List<Matiere>> matieresParUe = matiereDao.findByClasse(classeId).stream()
                .collect(Collectors.groupingBy(m -> m.getUe().getId()));
        // etudiantId -> matiereId -> note effective
        Map<Long, Map<Long, BigDecimal>> notes = new HashMap<>();
        for (Note n : noteDao.findByClasseAnnee(classeId, annee)) {
            if (n.getSession() == SessionNote.RATTRAPAGE && session == SessionNote.NORMALE) {
                continue;
            }
            notes.computeIfAbsent(n.getEtudiant().getId(), k -> new HashMap<>())
                    .merge(n.getMatiere().getId(), n.getValeur(), BigDecimal::max);
        }
        MoyenneCalculator.Regles regles = config.regles();

        List<Inscription> inscriptions = inscriptionDao.findByClasseAnnee(classeId, annee);
        Map<Etudiant, Resultat> calculs = new LinkedHashMap<>();
        for (Inscription i : inscriptions) {
            Map<Long, BigDecimal> notesEtudiant = notes.getOrDefault(i.getEtudiant().getId(), Map.of());
            List<UeInput> inputs = new ArrayList<>();
            for (UE ue : ues) {
                List<MatiereInput> ms = matieresParUe.getOrDefault(ue.getId(), List.of()).stream()
                        .map(m -> new MatiereInput(m.getCode(), m.getIntitule(), m.getCoefficient(), notesEtudiant.get(m.getId())))
                        .collect(Collectors.toList());
                inputs.add(new UeInput(ue.getCode(), ue.getIntitule(), ue.getCredits(), ms));
            }
            calculs.put(i.getEtudiant(), MoyenneCalculator.calculer(inputs, regles));
        }

        int effectif = calculs.size();
        List<ResultatEtudiant> resultats = new ArrayList<>();
        for (Map.Entry<Etudiant, Resultat> e : calculs.entrySet()) {
            Resultat r = e.getValue();
            int rang = 0;
            if (r.isComplet()) {
                rang = 1 + (int) calculs.values().stream()
                        .filter(o -> o.isComplet() && o.getMoyenneGenerale().compareTo(r.getMoyenneGenerale()) > 0).count();
            }
            resultats.add(new ResultatEtudiant(e.getKey(), r, rang, effectif));
        }
        resultats.sort(Comparator.comparingInt((ResultatEtudiant r) -> r.getRang() == 0 ? Integer.MAX_VALUE : r.getRang())
                .thenComparing(r -> r.getEtudiant().getNom()));
        return resultats;
    }

    public ResultatEtudiant pourEtudiant(Long etudiantId, String annee) {
        return pourEtudiant(etudiantId, annee, SessionNote.NORMALE, 0);
    }

    public ResultatEtudiant pourEtudiant(Long etudiantId, String annee, SessionNote session, int semestre) {
        Inscription i = inscriptionDao.findByEtudiantAnnee(etudiantId, annee)
                .orElseThrow(() -> new BusinessException("Cet étudiant n'est pas inscrit pour " + annee));
        return pourClasse(i.getClasse().getId(), annee, session, semestre).stream()
                .filter(r -> r.getEtudiant().getId().equals(etudiantId)).findFirst()
                .orElseThrow(() -> new BusinessException("Résultat introuvable"));
    }
}
