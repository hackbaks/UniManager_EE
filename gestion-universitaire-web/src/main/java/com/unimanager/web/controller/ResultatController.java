package com.unimanager.web.controller;

import com.unimanager.ejb.entity.Etudiant;
import com.unimanager.ejb.exception.BusinessException;
import com.unimanager.ejb.service.BulletinService;
import com.unimanager.ejb.service.DetteService;
import com.unimanager.ejb.service.IdentiteService;
import com.unimanager.ejb.service.PaiementService;
import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** Étudiant : consultation de ses résultats, bulletins (téléchargement PDF) et situation financière. */
@WebServlet("/etudiant/resultats")
public class ResultatController extends BaseController {
    private static final long serialVersionUID = 1L;

    @Inject
    private BulletinService bulletins;
    @Inject
    private PaiementService paiements;
    @Inject
    private IdentiteService identite;
    @Inject
    private DetteService dettes;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        try {
            Etudiant e = identite.etudiantCourant();
            req.setAttribute("etudiant", e);
            req.setAttribute("bulletins", bulletins.mesBulletins());
            req.setAttribute("echeancier", paiements.echeancier(e.getId()));
            req.setAttribute("solde", paiements.solde(e.getId()));
            req.setAttribute("planning", paiements.planning(e.getId()));
            req.setAttribute("dettes", dettes.dettesDe(e.getId()));
            try {
                req.setAttribute("resultat", bulletins.monResultatCourant());
            } catch (BusinessException ex) {
                req.setAttribute("infoResultat", ex.getMessage());
            }
        } catch (BusinessException ex) {
            req.setAttribute("erreur", ex.getMessage());
        }
        view(req, resp, "etudiant/resultats", "Mes résultats");
    }
}
