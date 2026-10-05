package com.unimanager.ejb.service;

import com.unimanager.ejb.config.ConfigurationSystem;
import com.unimanager.ejb.dao.ClasseDao;
import com.unimanager.ejb.dao.EtudiantDao;
import com.unimanager.ejb.dao.InscriptionDao;
import com.unimanager.ejb.entity.*;
import com.unimanager.ejb.exception.BusinessException;
import com.unimanager.ejb.security.Roles;
import jakarta.annotation.security.RolesAllowed;
import jakarta.ejb.Stateless;
import jakarta.inject.Inject;

import java.util.List;

/** Inscriptions et réinscriptions annuelles. */
@Stateless
public class InscriptionService {

    @Inject
    private InscriptionDao inscriptionDao;
    @Inject
    private EtudiantDao etudiantDao;
    @Inject
    private ClasseDao classeDao;
    @Inject
    private ConfigurationSystem config;
    @Inject
    private AuditService audit;
    @Inject
    private IdentiteService identite;

    @RolesAllowed(Roles.SCOLARITE)
    public Inscription inscrire(Long etudiantId, Long classeId, TypeInscription type) {
        String annee = config.anneeAcademique();
        Etudiant etudiant = etudiantDao.require(etudiantId);
        Classe classe = classeDao.require(classeId);
        if (etudiant.getStatut() != StatutDossier.VALIDE) {
            throw new BusinessException(etudiant.getNomComplet() + " : le dossier doit être validé avant l'inscription");
        }
        if (inscriptionDao.findByEtudiantAnnee(etudiantId, annee).isPresent()) {
            throw new BusinessException(etudiant.getNomComplet() + " est déjà inscrit(e) pour " + annee);
        }
        boolean dejaInscritAvant = !inscriptionDao.findByEtudiant(etudiantId).isEmpty();
        if (type == TypeInscription.INSCRIPTION && dejaInscritAvant) {
            throw new BusinessException(etudiant.getNomComplet() + " a déjà été inscrit(e) : utilisez la réinscription");
        }
        if (type == TypeInscription.REINSCRIPTION && !dejaInscritAvant) {
            throw new BusinessException(etudiant.getNomComplet() + " n'a aucune inscription antérieure : utilisez l'inscription");
        }
        Inscription i = new Inscription();
        i.setEtudiant(etudiant);
        i.setClasse(classe);
        i.setAnneeAcademique(annee);
        i.setType(type);
        i.setFraisTotal(config.fraisTotal());
        i.setEnregistrePar(identite.login());
        inscriptionDao.save(i);
        etudiant.setClasse(classe);
        audit.log("INSCRIPTION", "Inscription", i.getId(),
                etudiant.getMatricule() + " -> " + classe.getCode() + " (" + annee + ", " + type + ")");
        config.invalidate("stats.");
        return i;
    }

    @RolesAllowed({Roles.SCOLARITE, Roles.ADMIN, Roles.DIRECTEUR, Roles.COMPTABLE})
    public List<Inscription> anneeCourante() {
        return inscriptionDao.findByAnnee(config.anneeAcademique());
    }

    @RolesAllowed({Roles.SCOLARITE, Roles.ADMIN, Roles.DIRECTEUR, Roles.COMPTABLE, Roles.ETUDIANT})
    public List<Inscription> parEtudiant(Long etudiantId) {
        identite.verifierAccesEtudiant(etudiantId);
        return inscriptionDao.findByEtudiant(etudiantId);
    }
}
