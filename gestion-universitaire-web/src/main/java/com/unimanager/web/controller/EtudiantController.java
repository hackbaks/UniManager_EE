package com.unimanager.web.controller;

import com.unimanager.ejb.entity.Etudiant;
import com.unimanager.ejb.service.EtudiantService;
import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** Service Inscription : dossiers étudiants. */
@WebServlet("/scolarite/etudiants")
public class EtudiantController extends BaseController {
    private static final long serialVersionUID = 1L;

    @Inject
    private EtudiantService service;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String q = param(req, "q");
        req.setAttribute("q", q);
        req.setAttribute("etudiants", service.rechercher(q));
        Long editId = longParam(req, "edit");
        if (editId != null) {
            req.setAttribute("edition", service.trouver(editId));
        }
        view(req, resp, "scolarite/etudiants", "Dossiers étudiants");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String action = param(req, "action");
        if (action == null) action = "";
        Long id = longParam(req, "id");
        switch (action) {
            case "creer" -> attempt(req, "Dossier créé (en attente de validation)", () -> service.creer(lire(req)));
            case "modifier" -> attempt(req, "Dossier modifié", () -> service.modifier(id, lire(req)));
            case "valider" -> attempt(req, "Dossier validé — compte créé et identifiants envoyés par email", () -> service.valider(id));
            case "rejeter" -> attempt(req, "Dossier rejeté", () -> service.rejeter(id));
            case "supprimer" -> attempt(req, "Dossier supprimé", () -> service.supprimer(id));
            default -> flash(req, "error", "Action inconnue");
        }
        redirect(req, resp, "/scolarite/etudiants");
    }

    private Etudiant lire(HttpServletRequest req) {
        Etudiant e = new Etudiant();
        e.setNom(param(req, "nom"));
        e.setPrenom(param(req, "prenom"));
        e.setEmail(param(req, "email"));
        e.setTelephone(param(req, "telephone"));
        e.setDateNaissance(dateParam(req, "dateNaissance"));
        return e;
    }
}
