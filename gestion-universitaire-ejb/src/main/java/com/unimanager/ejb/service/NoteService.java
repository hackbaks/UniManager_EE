package com.unimanager.ejb.service;

import com.unimanager.ejb.config.ConfigurationSystem;
import com.unimanager.ejb.dao.*;
import com.unimanager.ejb.entity.*;
import com.unimanager.ejb.exception.BusinessException;
import com.unimanager.ejb.security.Roles;
import com.unimanager.ejb.util.ValidationUtil;
import jakarta.annotation.security.RolesAllowed;
import jakarta.ejb.Stateless;
import jakarta.inject.Inject;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.stream.Collectors;

/** Saisie et consultation des notes. L'enseignant ne peut saisir que dans ses propres matières. */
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
    private IdentiteService identite;

    @RolesAllowed(Roles.ENSEIGNANT)
    public List<Matiere> mesMatieres() {
        return matiereDao.findByEnseignant(identite.enseignantCourant().getId());
    }

    /** Étudiants inscrits cette année dans la classe de la matière. */
    @RolesAllowed(Roles.ENSEIGNANT)
    public List<Etudiant> etudiantsDeMatiere(Long matiereId) {
        Matiere m = matiereDeLEnseignant(matiereId);
        return inscriptionDao.findByClasseAnnee(m.getUe().getClasse().getId(), config.anneeAcademique())
                .stream().map(Inscription::getEtudiant).collect(Collectors.toList());
    }

    /** etudiantId -> note déjà saisie pour la matière (année courante). */
    @RolesAllowed(Roles.ENSEIGNANT)
    public Map<Long, Note> notesDeMatiere(Long matiereId) {
        matiereDeLEnseignant(matiereId);
        Map<Long, Note> map = new HashMap<>();
        noteDao.findByMatiere(matiereId, config.anneeAcademique()).forEach(n -> map.put(n.getEtudiant().getId(), n));
        return map;
    }

    @RolesAllowed(Roles.ENSEIGNANT)
    public Note saisir(Long matiereId, Long etudiantId, BigDecimal valeur) {
        Matiere matiere = matiereDeLEnseignant(matiereId);
        String annee = config.anneeAcademique();
        Etudiant etudiant = etudiantDao.require(etudiantId);

        Inscription inscription = inscriptionDao.findByEtudiantAnnee(etudiantId, annee)
                .orElseThrow(() -> new BusinessException(etudiant.getNomComplet() + " n'est pas inscrit(e) pour " + annee));
        if (!inscription.getClasse().getId().equals(matiere.getUe().getClasse().getId())) {
            throw new BusinessException(etudiant.getNomComplet() + " n'appartient pas à la classe de cette matière");
        }
        if (bulletinDao.findByEtudiantAnnee(etudiantId, annee).isPresent()) {
            throw new BusinessException("Résultats déjà validés pour " + etudiant.getNomComplet() + " : notes verrouillées");
        }

        BigDecimal v = valeur == null ? null : valeur.setScale(2, RoundingMode.HALF_UP);
        Note note = noteDao.find(etudiantId, matiereId, annee).orElse(null);
        String ancienne = note == null ? "—" : note.getValeur().toPlainString();
        if (note == null) {
            note = new Note();
            note.setEtudiant(etudiant);
            note.setMatiere(matiere);
            note.setAnneeAcademique(annee);
        }
        note.setValeur(v);
        note.setSaisiePar(identite.login());
        note.setDateSaisie(java.time.LocalDateTime.now());
        ValidationUtil.check(note);
        noteDao.save(note);
        audit.log("NOTE_SAISIE", "Note", note.getId(),
                etudiant.getMatricule() + " / " + matiere.getCode() + " : " + ancienne + " -> " + v);
        return note;
    }

    /** Saisie d'une colonne entière ; les valeurs nulles sont ignorées. @return nombre de notes enregistrées */
    @RolesAllowed(Roles.ENSEIGNANT)
    public int saisirLot(Long matiereId, Map<Long, BigDecimal> notes) {
        int n = 0;
        for (Map.Entry<Long, BigDecimal> e : notes.entrySet()) {
            if (e.getValue() != null) {
                saisir(matiereId, e.getKey(), e.getValue());
                n++;
            }
        }
        return n;
    }

    /** Notes d'un étudiant : lui-même, ou le personnel académique (l'enseignant ne voit que ses matières). */
    @RolesAllowed({Roles.ENSEIGNANT, Roles.DIRECTEUR, Roles.ADMIN, Roles.ETUDIANT})
    public List<Note> notesDeEtudiant(Long etudiantId) {
        identite.verifierAccesEtudiant(etudiantId);
        List<Note> notes = noteDao.findByEtudiant(etudiantId);
        if (identite.estEtudiant() || !isEnseignantSeulement()) {
            return notes;
        }
        Long ensId = identite.enseignantCourant().getId();
        return notes.stream()
                .filter(n -> n.getMatiere().getEnseignant() != null && n.getMatiere().getEnseignant().getId().equals(ensId))
                .collect(Collectors.toList());
    }

    private boolean isEnseignantSeulement() {
        return !(identite.isCallerInRoleAny(Roles.DIRECTEUR, Roles.ADMIN));
    }

    private Matiere matiereDeLEnseignant(Long matiereId) {
        Matiere m = matiereDao.require(matiereId);
        Enseignant ens = identite.enseignantCourant();
        if (m.getEnseignant() == null || !m.getEnseignant().getId().equals(ens.getId())) {
            throw new com.unimanager.ejb.exception.AccesRefuseException("Vous n'enseignez pas la matière " + m.getCode());
        }
        return m;
    }
}
