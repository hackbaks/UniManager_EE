package com.unimanager.ejb.service;

import com.unimanager.ejb.config.ConfigurationSystem;
import com.unimanager.ejb.dao.*;
import com.unimanager.ejb.entity.*;
import com.unimanager.ejb.exception.AccesRefuseException;
import com.unimanager.ejb.exception.BusinessException;
import com.unimanager.ejb.security.Roles;
import com.unimanager.ejb.util.ValidationUtil;
import jakarta.annotation.security.RolesAllowed;
import jakarta.ejb.Stateless;
import jakarta.inject.Inject;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Notes : saisie et modification par l'enseignant (ses matières uniquement), validation par l'enseignant,
 * sessions normale et de rattrapage. Une note validée n'est plus modifiable ; le Directeur peut déverrouiller
 * tant que les résultats de la session ne sont pas validés.
 */
@Stateless
public class NoteService {

    @Inject
    private NoteDao noteDao;
    @Inject
    private MatiereDao matiereDao;
    @Inject
    private EtudiantDao etudiantDao;
    @Inject
    private InscriptionDao inscriptionDao;
    @Inject
    private BulletinDao bulletinDao;
    @Inject
    private ConfigurationSystem config;
    @Inject
    private AuditService audit;
    @Inject
    private UtilisateurDao utilisateurDao;
    @Inject
    private NotificationInterneService internes;
    @Inject
    private IdentiteService identite;

    @RolesAllowed(Roles.ENSEIGNANT)
    public List<Matiere> mesMatieres() {
        return matiereDao.findByEnseignant(identite.enseignantCourant().getId());
    }

    /**
     * Étudiants dont l'inscription est validée dans la classe de la matière (année courante).
     * En session de rattrapage : uniquement ceux qui n'ont pas été « Admis » en session normale.
     */
    @RolesAllowed(Roles.ENSEIGNANT)
    public List<Etudiant> etudiantsDeMatiere(Long matiereId, SessionNote session) {
        Matiere m = matiereDeLEnseignant(matiereId);
        String annee = config.anneeAcademique();
        return inscriptionDao.findByClasseAnnee(m.getUe().getClasse().getId(), annee)
                .stream().map(Inscription::getEtudiant)
                .filter(e -> session != SessionNote.RATTRAPAGE || concerneParRattrapage(e.getId(), annee))
                .collect(Collectors.toList());
    }

    /** Concerné par le rattrapage : résultat de la session normale connu et différent de « Admis ». */
    private boolean concerneParRattrapage(Long etudiantId, String annee) {
        return bulletinDao.findAnnuel(etudiantId, annee, SessionNote.NORMALE)
                .map(b -> b.getDecision() != Decision.ADMIS).orElse(false);
    }

    /** Résultat d'un import Excel : nombre de notes importées ou liste des erreurs (rien n'est importé en cas d'erreur). */
    @lombok.Value
    public static class ImportResultat {
        int importees;
        List<String> erreurs;
    }

    /** Classeur modèle à remplir : matricule, nom, note (notes existantes préremplies). */
    @RolesAllowed(Roles.ENSEIGNANT)
    public byte[] modeleImport(Long matiereId, SessionNote session) {
        SessionNote s = session == null ? SessionNote.NORMALE : session;
        Map<Long, Note> existantes = notesDeMatiere(matiereId, s);
        List<List<String>> lignes = new java.util.ArrayList<>();
        for (Etudiant e : etudiantsDeMatiere(matiereId, s)) {
            Note n = existantes.get(e.getId());
            lignes.add(List.of(e.getMatricule(), e.getNomComplet(), n == null ? "" : n.getValeur().toPlainString()));
        }
        return com.unimanager.ejb.report.TableExport.xlsx("Notes " + s.name(), List.of("Matricule", "Étudiant", "Note"), lignes);
    }

    /**
     * Importe un classeur Excel (colonne A : matricule, colonne C ou B : note ; la 1re ligne d'en-tête est ignorée).
     * Tout est vérifié avant d'enregistrer : en cas d'erreur, aucune note n'est importée.
     */
    @RolesAllowed(Roles.ENSEIGNANT)
    public ImportResultat importerNotes(Long matiereId, SessionNote session, byte[] classeur) {
        SessionNote s = session == null ? SessionNote.NORMALE : session;
        Matiere matiere = matiereDeLEnseignant(matiereId);
        Map<String, Etudiant> parMatricule = new HashMap<>();
        etudiantsDeMatiere(matiereId, s).forEach(e -> parMatricule.put(e.getMatricule().toUpperCase(), e));
        List<String> erreurs = new java.util.ArrayList<>();
        Map<Long, BigDecimal> aImporter = new java.util.LinkedHashMap<>();
        try (org.apache.poi.ss.usermodel.Workbook wb = new org.apache.poi.xssf.usermodel.XSSFWorkbook(new java.io.ByteArrayInputStream(classeur))) {
            org.apache.poi.ss.usermodel.Sheet sheet = wb.getSheetAt(0);
            org.apache.poi.ss.usermodel.DataFormatter fmt = new org.apache.poi.ss.usermodel.DataFormatter();
            for (int r = 1; r <= sheet.getLastRowNum(); r++) {
                org.apache.poi.ss.usermodel.Row row = sheet.getRow(r);
                if (row == null) continue;
                String matricule = fmt.formatCellValue(row.getCell(0)).trim();
                String brut = fmt.formatCellValue(row.getCell(row.getLastCellNum() > 2 ? 2 : 1)).trim();
                if (matricule.isEmpty() && brut.isEmpty()) continue;
                if (brut.isEmpty()) continue; // note non renseignée : ignorée
                Etudiant e = parMatricule.get(matricule.toUpperCase());
                if (e == null) {
                    erreurs.add("ligne " + (r + 1) + " : matricule « " + matricule + " » inconnu dans cette classe (ou non concerné)");
                    continue;
                }
                try {
                    BigDecimal v = new BigDecimal(brut.replace(',', '.').replace(" ", ""));
                    if (v.compareTo(BigDecimal.ZERO) < 0 || v.compareTo(new BigDecimal("20")) > 0) {
                        erreurs.add("ligne " + (r + 1) + " : note " + brut + " hors de l'intervalle 0-20");
                    } else if (aImporter.put(e.getId(), v) != null) {
                        erreurs.add("ligne " + (r + 1) + " : matricule « " + matricule + " » en double");
                    }
                } catch (NumberFormatException ex) {
                    erreurs.add("ligne " + (r + 1) + " : note « " + brut + " » invalide");
                }
            }
        } catch (java.io.IOException | RuntimeException ex) {
            throw new BusinessException("Fichier illisible : fournissez un classeur Excel .xlsx");
        }
        if (aImporter.isEmpty() && erreurs.isEmpty()) {
            erreurs.add("Aucune note à importer dans le fichier");
        }
        if (!erreurs.isEmpty()) {
            return new ImportResultat(0, erreurs);
        }
        int n = saisirLot(matiereId, aImporter, s);
        audit.log("NOTES_IMPORTEES", "Matiere", matiereId, matiere.getCode() + " " + s.getLibelle() + " : " + n + " note(s) importée(s) depuis Excel");
        return new ImportResultat(n, List.of());
    }

    /** etudiantId -> note déjà saisie pour la matière dans la session (année courante). */
    @RolesAllowed(Roles.ENSEIGNANT)
    public Map<Long, Note> notesDeMatiere(Long matiereId, SessionNote session) {
        matiereDeLEnseignant(matiereId);
        Map<Long, Note> map = new HashMap<>();
        noteDao.findByMatiere(matiereId, config.anneeAcademique(), session).forEach(n -> map.put(n.getEtudiant().getId(), n));
        return map;
    }

    /** Crée ou modifie une note (tant qu'elle n'est pas validée). */
    @RolesAllowed(Roles.ENSEIGNANT)
    public Note saisir(Long matiereId, Long etudiantId, BigDecimal valeur, SessionNote session) {
        Matiere matiere = matiereDeLEnseignant(matiereId);
        String annee = config.anneeAcademique();
        SessionNote s = session == null ? SessionNote.NORMALE : session;
        Etudiant etudiant = etudiantDao.require(etudiantId);

        Inscription inscription = inscriptionDao.findByEtudiantAnnee(etudiantId, annee)
                .orElseThrow(() -> new BusinessException(etudiant.getNomComplet() + " n'est pas inscrit(e) pour " + annee));
        if (inscription.getStatut() != StatutInscription.VALIDEE) {
            throw new BusinessException("L'inscription de " + etudiant.getNomComplet() + " n'est pas encore validée");
        }
        if (!inscription.getClasse().getId().equals(matiere.getUe().getClasse().getId())) {
            throw new BusinessException(etudiant.getNomComplet() + " n'appartient pas à la classe de cette matière");
        }
        Long classeId = matiere.getUe().getClasse().getId();
        if (s == SessionNote.RATTRAPAGE) {
            if (!bulletinDao.classeValidee(classeId, annee, SessionNote.NORMALE)) {
                throw new BusinessException("La session de rattrapage s'ouvre après la validation des résultats de la session normale");
            }
            if (!concerneParRattrapage(etudiantId, annee)) {
                throw new BusinessException(etudiant.getNomComplet() + " n'est pas concerné(e) par le rattrapage (admis en session normale)");
            }
        }
        if (bulletinDao.existsPourSession(etudiantId, annee, s)) {
            throw new BusinessException("Résultats " + s.getLibelle().toLowerCase() + " déjà validés pour " + etudiant.getNomComplet() + " : notes verrouillées");
        }

        BigDecimal v = valeur == null ? null : valeur.setScale(2, RoundingMode.HALF_UP);
        Note note = noteDao.find(etudiantId, matiereId, annee, s).orElse(null);
        if (note != null && note.isValide()) {
            throw new BusinessException("La note de " + etudiant.getNomComplet() + " est validée : elle n'est plus modifiable");
        }
        String ancienne = note == null ? "aucune" : note.getValeur().toPlainString();
        if (note == null) {
            note = new Note();
            note.setEtudiant(etudiant);
            note.setMatiere(matiere);
            note.setAnneeAcademique(annee);
            note.setSession(s);
        }
        note.setValeur(v);
        note.setSaisiePar(identite.login());
        note.setDateSaisie(LocalDateTime.now());
        ValidationUtil.check(note);
        noteDao.save(note);
        audit.logChange("NOTE_SAISIE", "Note", note.getId(),
                (ancienne.equals("aucune") ? "Saisie" : "Modification") + " de la note de " + etudiant.getNom().toUpperCase()
                        + " " + etudiant.getPrenom() + " en " + matiere.getCode() + " (" + s.getLibelle().toLowerCase() + ")",
                ancienne, String.valueOf(v));
        return note;
    }

    /** Saisie d'une colonne entière ; les valeurs nulles sont ignorées. @return nombre de notes enregistrées */
    @RolesAllowed(Roles.ENSEIGNANT)
    public int saisirLot(Long matiereId, Map<Long, BigDecimal> notes, SessionNote session) {
        int n = 0;
        for (Map.Entry<Long, BigDecimal> e : notes.entrySet()) {
            if (e.getValue() != null) {
                saisir(matiereId, e.getKey(), e.getValue(), session);
                n++;
            }
        }
        return n;
    }

    /**
     * Validation des notes d'une matière par l'enseignant : elles deviennent non modifiables.
     * En session normale, tous les étudiants inscrits doivent avoir une note.
     *
     * @return nombre de notes validées
     */
    @RolesAllowed(Roles.ENSEIGNANT)
    public int validerNotes(Long matiereId, SessionNote session) {
        Matiere matiere = matiereDeLEnseignant(matiereId);
        String annee = config.anneeAcademique();
        SessionNote s = session == null ? SessionNote.NORMALE : session;
        List<Note> notes = noteDao.findByMatiere(matiereId, annee, s);
        if (s == SessionNote.NORMALE) {
            Set<Long> idsAvecNote = notes.stream().map(n -> n.getEtudiant().getId()).collect(Collectors.toSet());
            long manquantes = inscriptionDao.findByClasseAnnee(matiere.getUe().getClasse().getId(), annee).stream()
                    .filter(i -> !idsAvecNote.contains(i.getEtudiant().getId())).count();
            if (manquantes > 0) {
                throw new BusinessException("Validation impossible : " + manquantes + " étudiant(s) n'ont pas encore de note en " + matiere.getCode());
            }
        }
        int n = 0;
        for (Note note : notes) {
            if (!note.isValide()) {
                note.setValide(true);
                note.setDateValidation(LocalDateTime.now());
                n++;
            }
        }
        audit.log("NOTES_VALIDEES", "Matiere", matiereId, matiere.getCode() + " " + s.getLibelle() + " : " + n + " note(s) validée(s)");
        if (n > 0) {
            for (Utilisateur d : utilisateurDao.findByRole(Roles.DIRECTEUR)) {
                internes.creer(d.getLogin(), "Notes validées : " + matiere.getCode(),
                        identite.login() + " a validé " + n + " note(s) de " + matiere.getCode() + " — " + matiere.getIntitule()
                                + " (" + matiere.getUe().getClasse().getCode() + ", " + s.getLibelle().toLowerCase() + ").");
            }
        }
        return n;
    }

    /** Le Directeur rouvre la saisie d'une matière, tant que les résultats de la session ne sont pas validés. */
    @RolesAllowed(Roles.DIRECTEUR)
    public int deverrouillerNotes(Long matiereId, SessionNote session) {
        Matiere matiere = matiereDao.require(matiereId);
        String annee = config.anneeAcademique();
        SessionNote s = session == null ? SessionNote.NORMALE : session;
        if (bulletinDao.classeValidee(matiere.getUe().getClasse().getId(), annee, s)) {
            throw new BusinessException("Les résultats de la classe sont déjà validés pour cette session");
        }
        int n = 0;
        for (Note note : noteDao.findByMatiere(matiereId, annee, s)) {
            if (note.isValide()) {
                note.setValide(false);
                note.setDateValidation(null);
                n++;
            }
        }
        audit.logChange("NOTES_DEVERROUILLEES", "Matiere", matiereId, "Déverrouillage des notes de " + matiere.getCode(), "validées", "modifiables");
        return n;
    }

    /** Notes d'un étudiant : lui-même, ou le personnel académique (l'enseignant ne voit que ses matières). */
    @RolesAllowed({Roles.ENSEIGNANT, Roles.DIRECTEUR, Roles.ADMIN, Roles.ETUDIANT})
    public List<Note> notesDeEtudiant(Long etudiantId) {
        identite.verifierAccesEtudiant(etudiantId);
        List<Note> notes = noteDao.findByEtudiant(etudiantId);
        if (identite.estEtudiant() || identite.isCallerInRoleAny(Roles.DIRECTEUR, Roles.ADMIN)) {
            return notes;
        }
        Long ensId = identite.enseignantCourant().getId();
        return notes.stream()
                .filter(n -> n.getMatiere().getEnseignant() != null && n.getMatiere().getEnseignant().getId().equals(ensId))
                .collect(Collectors.toList());
    }

    private Matiere matiereDeLEnseignant(Long matiereId) {
        Matiere m = matiereDao.require(matiereId);
        Enseignant ens = identite.enseignantCourant();
        if (m.getEnseignant() == null || !m.getEnseignant().getId().equals(ens.getId())) {
            throw new AccesRefuseException("Vous n'enseignez pas la matière " + m.getCode());
        }
        return m;
    }
}
