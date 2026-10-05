package com.unimanager.web.controller;

import com.unimanager.ejb.entity.Etudiant;
import com.unimanager.ejb.entity.ModePaiement;
import com.unimanager.ejb.entity.MotifPaiement;
import com.unimanager.ejb.service.EtudiantService;
import com.unimanager.ejb.service.ExportService;
import com.unimanager.ejb.service.PaiementService;
import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.math.BigDecimal;

/** Comptabilité : enregistrement des paiements et historique. */
@WebServlet("/comptabilite/paiements")
public class PaiementController extends BaseController {
    private static final long serialVersionUID = 1L;

    @Inject
    private PaiementService paiements;
    @Inject
    private EtudiantService etudiants;
    @Inject
    private ExportService export;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        if (param(req, "export") != null) {
            download(resp, export.paiementsXlsx(),
                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", "paiements.xlsx");
            return;
        }
        String q = param(req, "q");
        req.setAttribute("q", q);
        if (q != null) {
            req.setAttribute("resultats", etudiants.rechercher(q));
        }
        Long etudiantId = longParam(req, "etudiantId");
        if (etudiantId != null) {
            Etudiant e = etudiants.trouver(etudiantId);
            req.setAttribute("etudiant", e);
            req.setAttribute("echeancier", paiements.echeancier(etudiantId));
            req.setAttribute("solde", paiements.solde(etudiantId));
        }
        req.setAttribute("recents", paiements.recents(15));
        req.setAttribute("motifs", MotifPaiement.values());
        req.setAttribute("modes", ModePaiement.values());
        view(req, resp, "comptabilite/paiements", "Paiements");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Long etudiantId = longParam(req, "etudiantId");
        BigDecimal montant;
        try {
            montant = decimalParam(req, "montant");
            MotifPaiement motif = enumParam(req, "motif", MotifPaiement.class);
            ModePaiement mode = enumParam(req, "mode", ModePaiement.class);
            BigDecimal m = montant;
            attempt(req, "Paiement enregistré — reçu envoyé par email", () -> paiements.enregistrer(etudiantId, m, motif, mode));
        } catch (com.unimanager.ejb.exception.BusinessException e) {
            flash(req, "error", e.getMessage());
        }
        redirect(req, resp, "/comptabilite/paiements" + (etudiantId == null ? "" : "?etudiantId=" + etudiantId));
    }
}
