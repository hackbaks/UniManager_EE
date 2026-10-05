package com.unimanager.web.controller;

import com.unimanager.ejb.config.ConfigurationSystem;
import com.unimanager.ejb.exception.BusinessException;
import com.unimanager.ejb.service.DeliberationService;
import com.unimanager.ejb.service.ExportService;
import com.unimanager.ejb.service.ReferentielService;
import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** Directeur des Études : délibérations automatiques, validation des résultats, export Excel. */
@WebServlet("/directeur/deliberations")
public class DeliberationController extends BaseController {
    private static final long serialVersionUID = 1L;

    @Inject
    private DeliberationService deliberations;
    @Inject
    private ReferentielService referentiel;
    @Inject
    private ExportService export;
    @Inject
    private ConfigurationSystem config;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setAttribute("classes", referentiel.classes());
        req.setAttribute("annee", config.anneeAcademique());
        Long classeId = longParam(req, "classeId");
        if (classeId != null) {
            if (param(req, "export") != null) {
                try {
                    download(resp, export.deliberationXlsx(classeId),
                            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                            "deliberation-" + classeId + "-" + config.anneeAcademique() + ".xlsx");
                } catch (BusinessException e) {
                    flash(req, "error", e.getMessage());
                    redirect(req, resp, "/directeur/deliberations?classeId=" + classeId);
                }
                return;
            }
            req.setAttribute("classe", referentiel.trouverClasse(classeId));
            req.setAttribute("resultats", deliberations.deliberer(classeId));
            req.setAttribute("valide", deliberations.estValide(classeId));
        }
        view(req, resp, "directeur/deliberations", "Délibérations");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Long classeId = longParam(req, "classeId");
        attempt(req, "Résultats validés — génération des bulletins et envoi des emails en cours (asynchrone)",
                () -> deliberations.valider(classeId));
        redirect(req, resp, "/directeur/deliberations?classeId=" + classeId);
    }
}
