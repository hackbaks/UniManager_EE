package com.unimanager.web.controller;

import com.unimanager.ejb.config.ConfigurationSystem;
import com.unimanager.ejb.service.StatistiqueService;
import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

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
        boolean voitStats = req.isUserInRole("ADMIN") || req.isUserInRole("DIRECTEUR")
                || req.isUserInRole("COMPTABLE") || req.isUserInRole("SCOLARITE");
        if (voitStats) {
            req.setAttribute("stats", statistiques.tableauDeBord());
        }
        view(req, resp, "dashboard", "Tableau de bord");
    }
}
