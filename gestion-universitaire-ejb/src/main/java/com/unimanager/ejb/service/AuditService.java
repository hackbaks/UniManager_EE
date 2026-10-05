package com.unimanager.ejb.service;

import com.unimanager.ejb.dao.AuditLogDao;
import com.unimanager.ejb.entity.AuditLog;
import com.unimanager.ejb.security.Roles;
import jakarta.annotation.Resource;
import jakarta.annotation.security.PermitAll;
import jakarta.annotation.security.RolesAllowed;
import jakarta.ejb.SessionContext;
import jakarta.ejb.Stateless;
import jakarta.inject.Inject;

import java.util.List;

/** Audit : qui ? quand ? quelle modification ? */
@Stateless
public class AuditService {

    @Resource
    private SessionContext ctx;

    @Inject
    private AuditLogDao dao;

    /** Journalise une action au nom de l'utilisateur connecté (ou "systeme"). */
    @PermitAll
    public void log(String action, String entite, Object entiteId, String details) {
        logAs(currentUser(), action, entite, entiteId, details);
    }

    @PermitAll
    public void logAs(String utilisateur, String action, String entite, Object entiteId, String details) {
        AuditLog a = new AuditLog();
        a.setUtilisateur(utilisateur);
        a.setAction(action);
        a.setEntite(entite);
        a.setEntiteId(entiteId == null ? null : String.valueOf(entiteId));
        a.setDetails(details != null && details.length() > 1000 ? details.substring(0, 1000) : details);
        dao.save(a);
    }

    /** Journalise une modification avec l'ancienne et la nouvelle valeur. */
    @PermitAll
    public void logChange(String action, String entite, Object entiteId, String description, String ancienne, String nouvelle) {
        AuditLog a = new AuditLog();
        a.setUtilisateur(currentUser());
        a.setAction(action);
        a.setEntite(entite);
        a.setEntiteId(entiteId == null ? null : String.valueOf(entiteId));
        a.setDetails(tronquer(description, 1000));
        a.setAncienneValeur(tronquer(ancienne, 500));
        a.setNouvelleValeur(tronquer(nouvelle, 500));
        dao.save(a);
    }

    private static String tronquer(String s, int max) {
        return s != null && s.length() > max ? s.substring(0, max) : s;
    }

    @RolesAllowed(Roles.ADMIN)
    public List<AuditLog> rechercher(String utilisateur, String action, java.time.LocalDate du, java.time.LocalDate au, int max) {
        return dao.search(utilisateur, action, du == null ? null : du.atStartOfDay(), au == null ? null : au.plusDays(1).atStartOfDay(), max);
    }

    /** Historique complet d'un étudiant : qui a fait quoi, quand, avec les valeurs avant/après. */
    @RolesAllowed(Roles.ADMIN)
    public List<AuditLog> historiqueEtudiant(Long etudiantId, String matricule) {
        return dao.historiqueEtudiant(etudiantId, matricule, 500);
    }

    @PermitAll
    public String currentUser() {
        try {
            String name = ctx.getCallerPrincipal().getName();
            return name == null || name.equalsIgnoreCase("anonymous") ? "systeme" : name;
        } catch (RuntimeException e) {
            return "systeme";
        }
    }
}
