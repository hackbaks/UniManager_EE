package com.unimanager.web.controller;

import com.unimanager.ejb.entity.StatutDossier;
import com.unimanager.ejb.entity.TypeInscription;
import com.unimanager.ejb.service.EtudiantService;
import com.unimanager.ejb.service.InscriptionService;
import com.unimanager.ejb.service.ReferentielService;
import com.unimanager.ejb.session.InscriptionSession;
import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** Inscriptions / réinscriptions via le panier (Stateful Session Bean lié à la session HTTP). */
@WebServlet("/scolarite/inscriptions")
public class InscriptionController extends BaseController {
    private static final long serialVersionUID = 1L;

    @Inject
    private InscriptionSession panier;
    @Inject
    private InscriptionService inscriptions;
    @Inject
    private EtudiantService etudiants;
    @Inject
    private ReferentielService referentiel;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String q = param(req, "q");
        req.setAttribute("q", q);
        if (q != null) {
            req.setAttribute("resultats", etudiants.rechercher(q).stream()
                    .filter(e -> e.getStatut() == StatutDossier.VALIDE).toList());
        }
        req.setAttribute("panier", panier.contenu());
        req.setAttribute("classes", referentiel.classes());
        req.setAttribute("inscriptions", inscriptions.anneeCourante());
        view(req, resp, "scolarite/inscriptions", "Inscriptions et réinscriptions");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String action = param(req, "action");
        if (action == null) action = "";
        switch (action) {
            case "ajouter" -> {
                Long etudiantId = longParam(req, "etudiantId");
                Long classeId = longParam(req, "classeId");
                TypeInscription type = enumParam(req, "type", TypeInscription.class);
                attempt(req, "Ajouté au panier", () -> panier.ajouter(etudiantId, classeId, type));
            }
            case "retirer" -> {
                Long id = longParam(req, "etudiantId");
                panier.retirer(id);
            }
            case "vider" -> panier.vider();
            case "valider" -> {
                int ok = panier.valider();
                int restantes = panier.taille();
                if (restantes == 0) {
                    flash(req, "success", ok + " inscription(s) enregistrée(s)");
                } else {
                    flash(req, "error", ok + " inscription(s) enregistrée(s) ; " + restantes
                            + " ligne(s) en erreur restent dans le panier");
                }
            }
            default -> flash(req, "error", "Action inconnue");
        }
        redirect(req, resp, "/scolarite/inscriptions");
    }
}
