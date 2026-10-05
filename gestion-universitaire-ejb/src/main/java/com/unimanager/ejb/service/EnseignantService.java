package com.unimanager.ejb.service;

import com.unimanager.ejb.config.ConfigurationSystem;
import com.unimanager.ejb.dao.EnseignantDao;
import com.unimanager.ejb.dao.InscriptionDao;
import com.unimanager.ejb.dao.MatiereDao;
import com.unimanager.ejb.entity.Classe;
import com.unimanager.ejb.entity.Enseignant;
import com.unimanager.ejb.entity.Matiere;
import com.unimanager.ejb.exception.BusinessException;
import com.unimanager.ejb.security.Roles;
import com.unimanager.ejb.util.ValidationUtil;
import jakarta.annotation.security.RolesAllowed;
import jakarta.ejb.Stateless;
import jakarta.inject.Inject;
import lombok.Value;

import java.util.*;

/** Enregistrement des enseignants, consultation des cours et des classes attribuées. */
@Stateless
public class EnseignantService {

    /** Classe attribuée à un enseignant avec ses matières et l'effectif de l'année courante. */
    @Value
    public static class ClasseAttribuee {
        Classe classe;
        long effectif;
        List<Matiere> matieres;
    }

    @Inject
    private EnseignantDao enseignantDao;
    @Inject
    private MatiereDao matiereDao;
    @Inject
    private InscriptionDao inscriptionDao;
    @Inject
    private ConfigurationSystem config;
    @Inject
    private IdentiteService identite;
    @Inject
    private AuditService audit;

    @RolesAllowed({Roles.DIRECTEUR, Roles.ADMIN})
    public List<Enseignant> lister() {
        return enseignantDao.findAllOrdered();
    }

    /** Enseignant sans compte de connexion ; le compte (rôle ENSEIGNANT) est créé par l'administrateur. */
    @RolesAllowed(Roles.DIRECTEUR)
    public Enseignant creer(String nomComplet, String email, String telephone, String specialite) {
        Enseignant e = new Enseignant();
        renseigner(e, nomComplet, email, telephone, specialite);
        enseignantDao.save(e);
        audit.log("ENSEIGNANT_CREE", "Enseignant", e.getId(), e.getNomComplet());
        return e;
    }

    @RolesAllowed(Roles.DIRECTEUR)
    public Enseignant modifier(Long id, String nomComplet, String email, String telephone, String specialite) {
        Enseignant e = enseignantDao.require(id);
        String avant = e.getNomComplet() + " / " + e.getEmail() + " / " + e.getTelephone() + " / " + e.getSpecialite();
        renseigner(e, nomComplet, email, telephone, specialite);
        audit.logChange("ENSEIGNANT_MODIFIE", "Enseignant", id, "Modification de la fiche enseignant", avant,
                e.getNomComplet() + " / " + e.getEmail() + " / " + e.getTelephone() + " / " + e.getSpecialite());
        return e;
    }

    /** Cours d'un enseignant (le Directeur peut consulter n'importe lequel ; l'enseignant les siens). */
    @RolesAllowed({Roles.DIRECTEUR, Roles.ADMIN})
    public List<Matiere> coursDe(Long enseignantId) {
        return matiereDao.findByEnseignant(enseignantId);
    }

    @RolesAllowed(Roles.ENSEIGNANT)
    public List<Matiere> mesCours() {
        return matiereDao.findByEnseignant(identite.enseignantCourant().getId());
    }

    @RolesAllowed(Roles.ENSEIGNANT)
    public List<ClasseAttribuee> mesClasses() {
        return classesDe(identite.enseignantCourant().getId());
    }

    @RolesAllowed({Roles.DIRECTEUR, Roles.ADMIN})
    public List<ClasseAttribuee> classesAttribuees(Long enseignantId) {
        return classesDe(enseignantId);
    }

    private List<ClasseAttribuee> classesDe(Long enseignantId) {
        Map<Long, List<Matiere>> parClasse = new LinkedHashMap<>();
        Map<Long, Classe> classes = new HashMap<>();
        for (Matiere m : matiereDao.findByEnseignant(enseignantId)) {
            Classe c = m.getUe().getClasse();
            classes.put(c.getId(), c);
            parClasse.computeIfAbsent(c.getId(), k -> new ArrayList<>()).add(m);
        }
        Map<Long, Long> effectifs = inscriptionDao.effectifsParClasse(config.anneeAcademique());
        List<ClasseAttribuee> result = new ArrayList<>();
        parClasse.forEach((id, ms) -> result.add(new ClasseAttribuee(classes.get(id), effectifs.getOrDefault(id, 0L), ms)));
        return result;
    }

    private void renseigner(Enseignant e, String nomComplet, String email, String telephone, String specialite) {
        e.setNomComplet(nomComplet == null ? null : nomComplet.trim());
        e.setEmail(email == null || email.isBlank() ? null : email.trim());
        e.setTelephone(telephone == null || telephone.isBlank() ? null : telephone.trim());
        e.setSpecialite(specialite == null || specialite.isBlank() ? null : specialite.trim());
        ValidationUtil.check(e);
        if (e.getNomComplet() == null || e.getNomComplet().isBlank()) {
            throw new BusinessException("Le nom de l'enseignant est obligatoire");
        }
    }
}
