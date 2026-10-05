package com.unimanager.web.controller;

import com.unimanager.ejb.config.ConfigurationSystem;
import com.unimanager.ejb.service.StatistiqueService;
import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** Tableau de bord : Administrateur, Comptabilité et Direction ont chacun leurs indicateurs. */
@WebServlet("/app/dashboard")
public class DashboardController extends BaseController {
    private static final long serialVersionUID = 1L;

    @Inject
    private StatistiqueService statistiques;
    @Inject
    private ConfigurationSystem config;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setAttribute("annee", config.anneeAcademique());
        req.setAttribute("devise", config.devise());
        if (req.isUserInRole("ADMIN")) {
            req.setAttribute("statsAdmin", statistiques.tableauAdmin());
        }
        if (req.isUserInRole("COMPTABLE")) {
            req.setAttribute("statsCompta", statistiques.tableauComptabilite());
        }
        if (req.isUserInRole("DIRECTEUR")) {
            req.setAttribute("statsDirection", statistiques.tableauDirection());
        }
        view(req, resp, "dashboard", "Tableau de bord");
    }
}
