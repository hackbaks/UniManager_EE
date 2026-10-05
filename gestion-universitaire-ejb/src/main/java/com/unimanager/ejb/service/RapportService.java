package com.unimanager.ejb.service;

import com.unimanager.ejb.calcul.Reussite;
import com.unimanager.ejb.config.ConfigurationSystem;
import com.unimanager.ejb.dao.*;
import com.unimanager.ejb.dto.Rapport;
import com.unimanager.ejb.dto.RapportType;
import com.unimanager.ejb.entity.*;
import com.unimanager.ejb.exception.AccesRefuseException;
import com.unimanager.ejb.report.TableExport;
import com.unimanager.ejb.security.Roles;
import jakarta.annotation.security.RolesAllowed;
import jakarta.ejb.Stateless;
import jakarta.inject.Inject;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/** Rapports et statistiques de l'année courante, avec export Excel et PDF. */
@Stateless
public class RapportService {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter MOIS = DateTimeFormatter.ofPattern("yyyy-MM");

    @Inject
    private InscriptionDao inscriptionDao;
    @Inject
    private EtudiantDao etudiantDao;
    @Inject
    private PaiementDao paiementDao;
    @Inject
    private BulletinDao bulletinDao;
    @Inject
    private EcheanceDao echeanceDao;
    @Inject
    private ConfigurationSystem config;
    @Inject
    private IdentiteService identite;

    /** Rapports que l'appelant a le droit de consulter. */
    @RolesAllowed({Roles.SCOLARITE, Roles.COMPTABLE, Roles.DIRECTEUR, Roles.ADMIN})
    public List<RapportType> disponibles() {
        return Arrays.stream(RapportType.values())
                .filter(t -> identite.isCallerInRoleAny(t.getRoles())).collect(Collectors.toList());
    }

    /** Années pour lesquelles des rapports existent (année courante comprise), la plus récente d'abord. */
    @RolesAllowed({Roles.SCOLARITE, Roles.COMPTABLE, Roles.DIRECTEUR, Roles.ADMIN})
    public List<String> anneesDisponibles() {
        java.util.TreeSet<String> annees = new java.util.TreeSet<>(Comparator.reverseOrder());
        annees.addAll(inscriptionDao.anneesDisponibles());
        annees.add(config.anneeAcademique());
        return new ArrayList<>(annees);
    }

    @RolesAllowed({Roles.SCOLARITE, Roles.COMPTABLE, Roles.DIRECTEUR, Roles.ADMIN})
    public Rapport generer(RapportType type, Long classeId, String anneeDemandee) {
        if (!identite.isCallerInRoleAny(type.getRoles())) {
            throw new AccesRefuseException("Vous n'avez pas accès à ce rapport");
        }
        String annee = anneeDemandee == null || anneeDemandee.isBlank() ? config.anneeAcademique() : anneeDemandee.trim();
        if (!annee.matches("\\d{4}-\\d{4}")) {
            throw new com.unimanager.ejb.exception.BusinessException("Année académique invalide : " + annee);
        }
        return switch (type) {
            case INSCRITS -> inscrits(annee, classeId);
            case NON_INSCRITS -> nonInscrits(annee);
            case DEBITEURS -> debiteurs(annee, classeId);
            case REUSSITE_CLASSE -> reussite(type, annee, b -> b.getClasse().getCode() + " — " + b.getClasse().getLibelle(), "Classe");
            case REUSSITE_FILIERE -> reussite(type, annee, b -> b.getClasse().getFiliere().getLibelle(), "Filière");
            case RECETTES -> recettes(annee);
        };
    }

    @RolesAllowed({Roles.SCOLARITE, Roles.COMPTABLE, Roles.DIRECTEUR, Roles.ADMIN})
    public byte[] exporterXlsx(RapportType type, Long classeId, String annee) {
        Rapport r = generer(type, classeId, annee);
        return TableExport.xlsx(r.getTitre(), r.getColonnes(), r.getLignes());
    }

    @RolesAllowed({Roles.SCOLARITE, Roles.COMPTABLE, Roles.DIRECTEUR, Roles.ADMIN})
    public byte[] exporterPdf(RapportType type, Long classeId, String annee) {
        Rapport r = generer(type, classeId, annee);
        return TableExport.pdf(r.getTitre(), config.get(ConfigurationSystem.UNIVERSITE) + " — édité le " + LocalDateTime.now().format(DATE), r.getColonnes(), r.getLignes());
    }

    // ---------- construction des rapports ----------

    private Rapport inscrits(String annee, Long classeId) {
        List<List<String>> lignes = new ArrayList<>();
        for (Inscription i : inscriptionDao.findByAnnee(annee)) {
            if (classeId != null && !i.getClasse().getId().equals(classeId)) continue;
            Etudiant e = i.getEtudiant();
            lignes.add(List.of(e.getMatricule(), e.getNom(), e.getPrenom(), e.getSexe() == null ? "" : e.getSexe().name(),
                    i.getClasse().getCode(), i.getClasse().getFiliere().getLibelle(), i.getClasse().getNiveau().getCode(),
                    i.getType().name(), i.getStatut().getLibelle(), i.getDateInscription().format(DATE)));
        }
        return new Rapport(RapportType.INSCRITS, "Étudiants inscrits " + annee,
                List.of("Matricule", "Nom", "Prénom", "Sexe", "Classe", "Filière", "Niveau", "Type", "Statut", "Date"), lignes);
    }

    private Rapport nonInscrits(String annee) {
        List<List<String>> lignes = new ArrayList<>();
        for (Etudiant e : etudiantDao.nonInscrits(annee)) {
            lignes.add(List.of(e.getMatricule(), e.getNom(), e.getPrenom(), e.getEmail(),
                    e.getTelephone() == null ? "" : e.getTelephone()));
        }
        return new Rapport(RapportType.NON_INSCRITS, "Étudiants non inscrits en " + annee,
                List.of("Matricule", "Nom", "Prénom", "Email", "Téléphone"), lignes);
    }

    private Rapport debiteurs(String annee, Long classeId) {
        Map<Long, BigDecimal> paye = new HashMap<>();
        for (Paiement p : paiementDao.findByAnnee(annee)) {
            paye.merge(p.getEtudiant().getId(), p.getMontant(), BigDecimal::add);
        }
        Map<Long, List<EcheancePrevue>> plans = new HashMap<>();
        for (EcheancePrevue e : echeanceDao.findByAnnee(annee)) {
            plans.computeIfAbsent(e.getEtudiant().getId(), k -> new ArrayList<>()).add(e);
        }
        record Ligne(Inscription i, BigDecimal paye, BigDecimal reste) { }
        List<Ligne> debiteurs = new ArrayList<>();
        for (Inscription i : inscriptionDao.findByAnneeValidees(annee)) {
            if (classeId != null && !i.getClasse().getId().equals(classeId)) continue;
            BigDecimal p = paye.getOrDefault(i.getEtudiant().getId(), BigDecimal.ZERO);
            BigDecimal reste = i.getFraisTotal().subtract(p);
            if (reste.signum() > 0) debiteurs.add(new Ligne(i, p, reste));
        }
        debiteurs.sort(Comparator.comparing(Ligne::reste).reversed());
        List<List<String>> lignes = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;
        for (Ligne l : debiteurs) {
            Etudiant e = l.i().getEtudiant();
            lignes.add(List.of(e.getMatricule(), e.getNom() + " " + e.getPrenom(), l.i().getClasse().getCode(),
                    TableExport.montant(l.i().getFraisTotal()), TableExport.montant(l.paye()), TableExport.montant(l.reste()),
                    TableExport.montant(PaiementService.montantEnRetard(plans.getOrDefault(e.getId(), List.of()), l.paye()))));
            total = total.add(l.reste());
        }
        lignes.add(List.of("TOTAL", debiteurs.size() + " débiteur(s)", "", "", "", TableExport.montant(total), ""));
        return new Rapport(RapportType.DEBITEURS, "Étudiants débiteurs " + annee + " (" + config.devise() + ")",
                List.of("Matricule", "Étudiant", "Classe", "Montant dû", "Payé", "Reste à payer", "Dont en retard"), lignes);
    }

    private Rapport reussite(RapportType type, String annee, java.util.function.Function<Bulletin, String> cle, String libelleGroupe) {
        List<Bulletin> retenus = Reussite.retenus(bulletinDao.findAnnuelsAnnee(annee));
        List<List<String>> lignes = new ArrayList<>();
        for (Reussite.Stat s : Reussite.parGroupe(retenus, cle)) {
            lignes.add(List.of(s.getLibelle(), String.valueOf(s.getTotal()), String.valueOf(s.getAdmis()),
                    String.valueOf(s.getAdmisAvecDette()), String.valueOf(s.getRedoublants()),
                    String.valueOf(s.getAjournes()), s.getTaux() + " %"));
        }
        Reussite.Stat g = Reussite.global(retenus);
        lignes.add(List.of("TOTAL", String.valueOf(g.getTotal()), String.valueOf(g.getAdmis()), String.valueOf(g.getAdmisAvecDette()),
                String.valueOf(g.getRedoublants()), String.valueOf(g.getAjournes()), g.getTaux() + " %"));
        return new Rapport(type, type.getLibelle() + " — " + annee,
                List.of(libelleGroupe, "Étudiants", "Admis", "Admis avec dette", "Redoublent", "Ajournés", "Taux de réussite"), lignes);
    }

    private Rapport recettes(String annee) {
        Map<String, long[]> mois = new TreeMap<>();
        Map<String, BigDecimal> moisMontant = new TreeMap<>();
        Map<String, long[]> motifs = new TreeMap<>();
        Map<String, BigDecimal> motifMontant = new TreeMap<>();
        BigDecimal total = BigDecimal.ZERO;
        int n = 0;
        for (Paiement p : paiementDao.findByAnnee(annee)) {
            String m = p.getDatePaiement().format(MOIS);
            mois.computeIfAbsent(m, k -> new long[1])[0]++;
            moisMontant.merge(m, p.getMontant(), BigDecimal::add);
            motifs.computeIfAbsent(p.getMotif().name(), k -> new long[1])[0]++;
            motifMontant.merge(p.getMotif().name(), p.getMontant(), BigDecimal::add);
            total = total.add(p.getMontant());
            n++;
        }
        List<List<String>> lignes = new ArrayList<>();
        mois.forEach((k, v) -> lignes.add(List.of("Mois", k, String.valueOf(v[0]), TableExport.montant(moisMontant.get(k)))));
        motifs.forEach((k, v) -> lignes.add(List.of("Motif", k, String.valueOf(v[0]), TableExport.montant(motifMontant.get(k)))));
        lignes.add(List.of("TOTAL", "", String.valueOf(n), TableExport.montant(total)));
        return new Rapport(RapportType.RECETTES, "Recettes financières " + annee + " (" + config.devise() + ")",
                List.of("Rubrique", "Détail", "Paiements", "Montant"), lignes);
    }
}
