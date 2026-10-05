package com.unimanager.web.controller;

import com.unimanager.ejb.dto.Rapport;
import com.unimanager.ejb.dto.RapportType;
import com.unimanager.ejb.service.RapportService;
import com.unimanager.ejb.service.ReferentielService;
import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** Rapports et statistiques : affichage, export PDF et Excel. */
@WebServlet("/rapports/consulter")
public class RapportController extends BaseController {
    private static final long serialVersionUID = 1L;

    @Inject
    private RapportService service;
    @Inject
    private ReferentielService referentiel;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setAttribute("types", service.disponibles());
        req.setAttribute("classes", referentiel.classes());
        RapportType type = enumParam(req, "type", RapportType.class);
        Long classeId = longParam(req, "classeId");
        String format = param(req, "format");
        if (type != null) {
            if ("pdf".equals(format)) {
                download(resp, service.exporterPdf(type, classeId), "application/pdf", "rapport-" + type.name().toLowerCase() + ".pdf");
                return;
            }
            if ("xlsx".equals(format)) {
                download(resp, service.exporterXlsx(type, classeId),
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", "rapport-" + type.name().toLowerCase() + ".xlsx");
                return;
            }
            Rapport r = service.generer(type, classeId);
            req.setAttribute("rapport", r);
            req.setAttribute("type", type);
            req.setAttribute("classeId", classeId);
        }
        view(req, resp, "rapports", "Rapports et statistiques");
    }
}
