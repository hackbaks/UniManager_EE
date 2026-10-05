package com.unimanager.ejb.service;

import com.unimanager.ejb.dao.EnseignantDao;
import com.unimanager.ejb.dao.EtudiantDao;
import com.unimanager.ejb.entity.Enseignant;
import com.unimanager.ejb.entity.Etudiant;
import com.unimanager.ejb.exception.BusinessException;
import com.unimanager.ejb.security.Roles;
import jakarta.annotation.Resource;
import jakarta.annotation.security.DeclareRoles;
import jakarta.annotation.security.PermitAll;
import jakarta.ejb.SessionContext;
import jakarta.ejb.Stateless;
import jakarta.inject.Inject;

/**
 * Identité de l'appelant. L'identité Elytron est propagée aux appels EJB imbriqués :
 * ce bean voit donc toujours l'utilisateur connecté d'origine.
 */
@Stateless
@PermitAll
@DeclareRoles({Roles.ADMIN, Roles.SCOLARITE, Roles.COMPTABLE, Roles.ENSEIGNANT, Roles.ETUDIANT, Roles.DIRECTEUR})
public class IdentiteService {

    @Resource
    private SessionContext ctx;

    @Inject
    private EtudiantDao etudiantDao;

    @Inject
    private EnseignantDao enseignantDao;

    public String login() {
        return ctx.getCallerPrincipal().getName();
    }

    public boolean estEtudiant() {
        return ctx.isCallerInRole(Roles.ETUDIANT);
    }

    public boolean isCallerInRoleAny(String... roles) {
        for (String r : roles) {
            if (ctx.isCallerInRole(r)) return true;
        }
        return false;
    }

    public Etudiant etudiantCourant() {
        return etudiantDao.findByLogin(login())
                .orElseThrow(() -> new BusinessException("Aucun dossier étudiant n'est associé à ce compte"));
    }

    public Enseignant enseignantCourant() {
        return enseignantDao.findByLogin(login())
                .orElseThrow(() -> new BusinessException("Aucun profil enseignant n'est associé à ce compte"));
    }

    /** Un étudiant ne peut consulter que ses propres données. */
    public void verifierAccesEtudiant(Long etudiantId) {
        if (estEtudiant() && !etudiantCourant().getId().equals(etudiantId)) {
            throw new com.unimanager.ejb.exception.AccesRefuseException("Accès refusé : ces données ne vous appartiennent pas");
        }
    }
}
