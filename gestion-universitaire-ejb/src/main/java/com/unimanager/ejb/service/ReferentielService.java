package com.unimanager.ejb.service;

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

/** Référentiel académique : filières, classes, UE, matières (écriture : Directeur des Études). */
@Stateless
public class ReferentielService {

    private static final String[] LECTURE = {Roles.DIRECTEUR, Roles.SCOLARITE, Roles.ENSEIGNANT, Roles.ADMIN, Roles.COMPTABLE};

    @Inject
    private FiliereDao filiereDao;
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
    public Classe creerClasse(String code, String libelle, String niveau, Long filiereId) {
        Classe c = new Classe();
        c.setCode(trim(code));
        c.setLibelle(trim(libelle));
        c.setNiveau(trim(niveau));
        c.setFiliere(filiereDao.require(filiereId));
        ValidationUtil.check(c);
        if (classeDao.existsByCode(c.getCode())) {
            throw new BusinessException("La classe '" + c.getCode() + "' existe déjà");
        }
        classeDao.save(c);
        audit.log("CLASSE_CREEE", "Classe", c.getId(), c.getCode());
        return c;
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
        m.setEnseignant(enseignantId == null ? null : enseignantDao.require(enseignantId));
        audit.log("ENSEIGNANT_AFFECTE", "Matiere", m.getId(),
                m.getCode() + " -> " + (m.getEnseignant() == null ? "aucun" : m.getEnseignant().getNomComplet()));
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
