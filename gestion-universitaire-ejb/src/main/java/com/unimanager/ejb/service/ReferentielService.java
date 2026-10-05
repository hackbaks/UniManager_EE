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
import java.util.List;
import java.util.Map;

/** Référentiel académique : filières, classes, UE, matières (écriture : Directeur des Études). */
@Stateless
public class ReferentielService {

    private static final String[] LECTURE = {Roles.DIRECTEUR, Roles.SCOLARITE, Roles.ENSEIGNANT, Roles.ADMIN, Roles.COMPTABLE};

    @Inject
    private FiliereDao filiereDao;
    @Inject
    private NiveauDao niveauDao;
    @Inject
    private InscriptionDao inscriptionDao;
    @Inject
    private ConfigurationSystem config;
    @Inject
    private ClasseDao classeDao;
    @Inject
    private UEDao ueDao;
    @Inject
    private MatiereDao matiereDao;
    @Inject
    private EnseignantDao enseignantDao;
    @Inject
    private NoteDao noteDao;
    @Inject
    private AuditService audit;

    // ---------- lecture ----------

    @RolesAllowed({Roles.DIRECTEUR, Roles.SCOLARITE, Roles.ENSEIGNANT, Roles.ADMIN, Roles.COMPTABLE})
    public List<Filiere> filieres() {
        return filiereDao.findAllOrdered();
    }

    @RolesAllowed({Roles.DIRECTEUR, Roles.SCOLARITE, Roles.ENSEIGNANT, Roles.ADMIN, Roles.COMPTABLE})
    public List<Niveau> niveaux() {
        return niveauDao.findAllOrdered();
    }

    /** classeId -> effectif de l'année courante (inscriptions validées). */
    @RolesAllowed({Roles.DIRECTEUR, Roles.SCOLARITE, Roles.ENSEIGNANT, Roles.ADMIN, Roles.COMPTABLE})
    public Map<Long, Long> effectifs() {
        return inscriptionDao.effectifsParClasse(config.anneeAcademique());
    }

    @RolesAllowed({Roles.DIRECTEUR, Roles.SCOLARITE, Roles.ENSEIGNANT, Roles.ADMIN, Roles.COMPTABLE})
    public List<Classe> classes() {
        return classeDao.findAllOrdered();
    }

    @RolesAllowed({Roles.DIRECTEUR, Roles.SCOLARITE, Roles.ENSEIGNANT, Roles.ADMIN, Roles.COMPTABLE})
    public Classe trouverClasse(Long id) {
        return classeDao.require(id);
    }

    @RolesAllowed({Roles.DIRECTEUR, Roles.SCOLARITE, Roles.ENSEIGNANT, Roles.ADMIN, Roles.COMPTABLE})
    public List<UE> ues() {
        return ueDao.findAllOrdered();
    }

    @RolesAllowed({Roles.DIRECTEUR, Roles.SCOLARITE, Roles.ENSEIGNANT, Roles.ADMIN, Roles.COMPTABLE})
    public List<Matiere> matieres() {
        return matiereDao.findAllOrdered();
    }

    @RolesAllowed({Roles.DIRECTEUR, Roles.SCOLARITE, Roles.ENSEIGNANT, Roles.ADMIN, Roles.COMPTABLE})
    public List<Matiere> matieresDeClasse(Long classeId) {
        return matiereDao.findByClasse(classeId);
    }

    @RolesAllowed({Roles.DIRECTEUR, Roles.ADMIN})
    public List<Enseignant> enseignants() {
        return enseignantDao.findAllOrdered();
    }

    // ---------- écriture (Directeur des Études) ----------

    @RolesAllowed(Roles.DIRECTEUR)
    public Filiere creerFiliere(String code, String libelle) {
        Filiere f = new Filiere();
        f.setCode(trim(code));
        f.setLibelle(trim(libelle));
        ValidationUtil.check(f);
        if (filiereDao.existsByCode(f.getCode())) {
            throw new BusinessException("La filière '" + f.getCode() + "' existe déjà");
        }
        filiereDao.save(f);
        audit.log("FILIERE_CREEE", "Filiere", f.getId(), f.getCode());
        return f;
    }

    @RolesAllowed(Roles.DIRECTEUR)
    public Niveau creerNiveau(String code, String libelle, int ordre) {
        Niveau n = new Niveau();
        n.setCode(trim(code) == null ? null : trim(code).toUpperCase());
        n.setLibelle(trim(libelle));
        n.setOrdre(ordre);
        ValidationUtil.check(n);
        if (niveauDao.findByCode(n.getCode()).isPresent()) {
            throw new BusinessException("Le niveau '" + n.getCode() + "' existe déjà");
        }
        niveauDao.save(n);
        audit.log("NIVEAU_CREE", "Niveau", n.getId(), n.getCode());
        return n;
    }

    /** Frais null = valeurs par défaut des paramètres système. */
    @RolesAllowed(Roles.DIRECTEUR)
    public Classe creerClasse(String code, String libelle, Long niveauId, Long filiereId,
                              BigDecimal fraisInscription, BigDecimal fraisScolarite) {
        if ((fraisInscription != null && fraisInscription.signum() < 0) || (fraisScolarite != null && fraisScolarite.signum() < 0)) {
            throw new BusinessException("Les frais ne peuvent pas être négatifs");
        }
        Classe c = new Classe();
        c.setCode(trim(code));
        c.setLibelle(trim(libelle));
        c.setNiveau(niveauId == null ? null : niveauDao.require(niveauId));
        c.setFraisInscription(fraisInscription);
        c.setFraisScolarite(fraisScolarite);
        c.setFiliere(filiereDao.require(filiereId));
        ValidationUtil.check(c);
        if (classeDao.existsByCode(c.getCode())) {
            throw new BusinessException("La classe '" + c.getCode() + "' existe déjà");
        }
        classeDao.save(c);
        audit.log("CLASSE_CREEE", "Classe", c.getId(), c.getCode());
        return c;
    }

    /** Définit la classe d'accueil des étudiants admis (null : fin de cycle). */
    @RolesAllowed(Roles.DIRECTEUR)
    public void definirClasseSuivante(Long classeId, Long suivanteId) {
        Classe c = classeDao.require(classeId);
        Classe suivante = suivanteId == null ? null : classeDao.require(suivanteId);
        if (suivante != null && suivante.getId().equals(c.getId())) {
            throw new BusinessException("Une classe ne peut pas être sa propre classe suivante");
        }
        String ancienne = c.getClasseSuivante() == null ? "fin de cycle" : c.getClasseSuivante().getCode();
        c.setClasseSuivante(suivante);
        audit.logChange("CLASSE_SUIVANTE", "Classe", c.getId(), "Classe d'accueil des admis de " + c.getCode(), ancienne,
                suivante == null ? "fin de cycle" : suivante.getCode());
    }

    @RolesAllowed(Roles.DIRECTEUR)
    public UE creerUE(String code, String intitule, int credits, int semestre, Long classeId) {
        UE ue = new UE();
        ue.setCode(trim(code));
        ue.setIntitule(trim(intitule));
        ue.setCredits(credits);
        ue.setSemestre(semestre);
        ue.setClasse(classeDao.require(classeId));
        ValidationUtil.check(ue);
        if (ueDao.existsByCode(ue.getCode())) {
            throw new BusinessException("L'UE '" + ue.getCode() + "' existe déjà");
        }
        ueDao.save(ue);
        audit.log("UE_CREEE", "UE", ue.getId(), ue.getCode() + " (" + credits + " crédits)");
        return ue;
    }

    @RolesAllowed(Roles.DIRECTEUR)
    public void supprimerUE(Long id) {
        UE ue = ueDao.require(id);
        if (matiereDao.countByUe(id) > 0) {
            throw new BusinessException("Impossible de supprimer l'UE " + ue.getCode() + " : elle contient des matières");
        }
        ueDao.remove(ue);
        audit.log("UE_SUPPRIMEE", "UE", id, ue.getCode());
    }

    @RolesAllowed(Roles.DIRECTEUR)
    public Matiere creerMatiere(String code, String intitule, BigDecimal coefficient, Long ueId, Long enseignantId) {
        Matiere m = new Matiere();
        m.setCode(trim(code));
        m.setIntitule(trim(intitule));
        m.setCoefficient(coefficient);
        m.setUe(ueDao.require(ueId));
        if (enseignantId != null) {
            m.setEnseignant(enseignantDao.require(enseignantId));
        }
        ValidationUtil.check(m);
        if (matiereDao.existsByCode(m.getCode())) {
            throw new BusinessException("La matière '" + m.getCode() + "' existe déjà");
        }
        matiereDao.save(m);
        audit.log("MATIERE_CREEE", "Matiere", m.getId(), m.getCode() + " coef " + coefficient);
        return m;
    }

    @RolesAllowed(Roles.DIRECTEUR)
    public void affecterEnseignant(Long matiereId, Long enseignantId) {
        Matiere m = matiereDao.require(matiereId);
        String ancien = m.getEnseignant() == null ? "aucun" : m.getEnseignant().getNomComplet();
        m.setEnseignant(enseignantId == null ? null : enseignantDao.require(enseignantId));
        audit.logChange("ENSEIGNANT_AFFECTE", "Matiere", m.getId(), "Affectation de la matière " + m.getCode(), ancien,
                m.getEnseignant() == null ? "aucun" : m.getEnseignant().getNomComplet());
    }

    @RolesAllowed(Roles.DIRECTEUR)
    public void supprimerMatiere(Long id) {
        Matiere m = matiereDao.require(id);
        if (noteDao.countByMatiere(id) > 0) {
            throw new BusinessException("Impossible de supprimer la matière " + m.getCode() + " : des notes existent");
        }
        matiereDao.remove(m);
        audit.log("MATIERE_SUPPRIMEE", "Matiere", id, m.getCode());
    }

    private static String trim(String s) {
        return s == null ? null : s.trim();
    }
}
