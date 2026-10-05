package com.unimanager.web.controller;

import com.unimanager.ejb.service.EnseignantService;
import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** Directeur des Études : enregistrement des enseignants, cours enseignés et classes attribuées. */
@WebServlet("/directeur/enseignants")
public class EnseignantController extends BaseController {
    private static final long serialVersionUID = 1L;

    @Inject
    private EnseignantService service;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setAttribute("enseignants", service.lister());
        Long id = longParam(req, "id");
        if (id != null) {
            req.setAttribute("selection", service.lister().stream().filter(e -> e.getId().equals(id)).findFirst().orElse(null));
            req.setAttribute("cours", service.coursDe(id));
            req.setAttribute("classes", service.classesAttribuees(id));
        }
        view(req, resp, "directeur/enseignants", "Enseignants");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Long id = longParam(req, "id");
        if ("modifier".equals(param(req, "action"))) {
            attempt(req, "Enseignant modifié", () -> service.modifier(id, param(req, "nomComplet"), param(req, "email"),
                    param(req, "telephone"), param(req, "specialite")));
        } else {
            attempt(req, "Enseignant enregistré (le compte de connexion se crée dans Utilisateurs, rôle Enseignant)",
                    () -> service.creer(param(req, "nomComplet"), param(req, "email"), param(req, "telephone"), param(req, "specialite")));
        }
        redirect(req, resp, "/directeur/enseignants");
    }
}
