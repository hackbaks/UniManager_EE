package com.unimanager.web.controller;

import com.unimanager.ejb.dto.UtilisateurForm;
import com.unimanager.ejb.service.UtilisateurService;
import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.Arrays;
import java.util.HashSet;

/** Administration : utilisateurs et rôles. */
@WebServlet("/admin/utilisateurs")
public class UtilisateurController extends BaseController {
    private static final long serialVersionUID = 1L;

    @Inject
    private UtilisateurService service;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setAttribute("utilisateurs", service.lister());
        Long edit = longParam(req, "edit");
        if (edit != null) {
            req.setAttribute("edition", service.lister().stream().filter(u -> u.getId().equals(edit)).findFirst().orElse(null));
        }
        req.setAttribute("roles", service.roles());
        view(req, resp, "admin/utilisateurs", "Utilisateurs et rôles");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String action = param(req, "action");
        if (action == null) action = "";
        switch (action) {
            case "creer" -> {
                UtilisateurForm f = new UtilisateurForm();
                f.setLogin(param(req, "login"));
                f.setEmail(param(req, "email"));
                f.setNomComplet(param(req, "nomComplet"));
                f.setMotDePasse(req.getParameter("motDePasse"));
                String[] roles = req.getParameterValues("roles");
                f.setRoles(roles == null ? new HashSet<>() : new HashSet<>(Arrays.asList(roles)));
                attempt(req, "Utilisateur créé", () -> service.creer(f));
            }
            case "roles" -> {
                String[] roles = req.getParameterValues("roles");
                Long id = longParam(req, "id");
                attempt(req, "Rôles mis à jour", () ->
                        service.modifierRoles(id, roles == null ? new HashSet<>() : new HashSet<>(Arrays.asList(roles))));
            }
            case "activer" -> {
                Long id = longParam(req, "id");
                boolean actif = Boolean.parseBoolean(req.getParameter("actif"));
                attempt(req, actif ? "Compte activé" : "Compte désactivé", () -> service.activer(id, actif));
            }
            case "modifier" -> {
                Long id = longParam(req, "id");
                attempt(req, "Compte modifié", () -> service.modifier(id, param(req, "nomComplet"), param(req, "email")));
            }
            case "deverrouiller" -> {
                Long id = longParam(req, "id");
                attempt(req, "Compte déverrouillé", () -> service.deverrouiller(id));
            }
            case "reset" -> {
                Long id = longParam(req, "id");
                String[] temporaire = new String[1];
                if (attempt(req, null, () -> temporaire[0] = service.reinitialiserMotDePasse(id))) {
                    flash(req, "success", "Mot de passe temporaire : " + temporaire[0] + " (envoyé aussi par email)");
                }
            }
            default -> flash(req, "error", "Action inconnue");
        }
        redirect(req, resp, "/admin/utilisateurs");
    }
}
