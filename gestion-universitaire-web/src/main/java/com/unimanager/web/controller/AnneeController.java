package com.unimanager.web.controller;

import com.unimanager.ejb.service.AnneeService;
import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** Directeur des Études : clôture de l'année académique et ouverture de la suivante. */
@WebServlet("/directeur/annee")
public class AnneeController extends BaseController {
    private static final long serialVersionUID = 1L;

    @Inject
    private AnneeService service;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setAttribute("apercu", service.apercu());
        view(req, resp, "directeur/annee", "Clôture de l'année académique");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String nouvelle = param(req, "nouvelleAnnee");
        if (param(req, "confirmation") == null) {
            flash(req, "error", "Cochez la case de confirmation : la clôture est définitive");
        } else {
            AnneeService.Resultat[] r = new AnneeService.Resultat[1];
            if (attempt(req, null, () -> r[0] = service.cloturer(nouvelle))) {
                flash(req, "success", "Année " + nouvelle + " ouverte : " + r[0].getPreInscrits() + " pré-inscription(s) à valider, "
                        + r[0].getRedoublants() + " redoublant(s), " + r[0].getDettes() + " dette(s) UE, "
                        + r[0].getFinDeCycle() + " fin de cycle, " + r[0].getAjournes() + " ajourné(s)");
            }
        }
        redirect(req, resp, "/directeur/annee");
    }
}
