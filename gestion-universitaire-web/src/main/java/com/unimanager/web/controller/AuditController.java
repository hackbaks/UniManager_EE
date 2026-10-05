package com.unimanager.web.controller;

import com.unimanager.ejb.entity.Etudiant;
import com.unimanager.ejb.service.AuditService;
import com.unimanager.ejb.service.EtudiantService;
import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** Journal d'audit : filtres utilisateur, action, période ; historique complet d'un étudiant. */
@WebServlet("/admin/audit")
public class AuditController extends BaseController {
    private static final long serialVersionUID = 1L;

    @Inject
    private AuditService audit;
    @Inject
    private EtudiantService etudiants;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String u = param(req, "u");
        String a = param(req, "a");
        req.setAttribute("filtreUtilisateur", u);
        req.setAttribute("filtreAction", a);
        req.setAttribute("filtreDu", param(req, "du"));
        req.setAttribute("filtreAu", param(req, "au"));
        Long etudiantId = longParam(req, "etudiant");
        if (etudiantId != null) {
            Etudiant e = etudiants.trouver(etudiantId);
            req.setAttribute("etudiant", e);
            req.setAttribute("logs", audit.historiqueEtudiant(etudiantId, e.getMatricule()));
        } else {
            req.setAttribute("logs", audit.rechercher(u, a, dateParam(req, "du"), dateParam(req, "au"), 300));
        }
        view(req, resp, "admin/audit", "Journal d'audit");
    }
}
