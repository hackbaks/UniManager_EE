package com.unimanager.web.controller;

import com.unimanager.ejb.entity.Etudiant;
import com.unimanager.ejb.service.BulletinService;
import com.unimanager.ejb.service.DetteService;
import com.unimanager.ejb.service.InscriptionService;
import com.unimanager.ejb.service.PaiementService;
import com.unimanager.ejb.service.EtudiantService;
import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * Fiche étudiant : identité, photo, historique des inscriptions et changements de classe, situation financière.
 * Les droits (personnel autorisé, ou l'étudiant lui-même) sont appliqués par les services.
 */
@WebServlet("/app/etudiant")
public class FicheEtudiantController extends BaseController {
    private static final long serialVersionUID = 1L;

    @Inject
    private EtudiantService etudiants;
    @Inject
    private InscriptionService inscriptions;
    @Inject
    private PaiementService paiements;
    @Inject
    private BulletinService bulletins;
    @Inject
    private DetteService dettes;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Long id = longParam(req, "id");
        Etudiant e = etudiants.trouver(id);
        req.setAttribute("etudiant", e);
        req.setAttribute("inscriptions", inscriptions.parEtudiant(id));
        req.setAttribute("changements", inscriptions.changementsDeClasse(id));
        req.setAttribute("dettes", dettes.dettesDe(id));
        req.setAttribute("peutModifier", req.isUserInRole("SCOLARITE"));
        if (req.isUserInRole("COMPTABLE") || req.isUserInRole("DIRECTEUR") || req.isUserInRole("ADMIN")) {
            req.setAttribute("solde", paiements.solde(id));
            req.setAttribute("echeancier", paiements.echeancier(id));
        }
        if (req.isUserInRole("DIRECTEUR") || req.isUserInRole("SCOLARITE") || req.isUserInRole("ADMIN")) {
            req.setAttribute("bulletins", bulletins.parEtudiant(id));
        }
        view(req, resp, "etudiant/fiche", "Fiche étudiant — " + e.getMatricule());
    }
}
