package com.unimanager.web.controller;

import com.unimanager.ejb.entity.Inscription;
import com.unimanager.ejb.entity.StatutDossier;
import com.unimanager.ejb.entity.StatutInscription;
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
import com.unimanager.ejb.exception.BusinessException;

/**
 * Inscriptions / réinscriptions : panier (Stateful Session Bean lié à la session HTTP), validation des
 * inscriptions et changement de classe.
 */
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
        try {
            switch (action) {
                case "ajouter" -> {
                    Long etudiantId = longParam(req, "etudiantId");
                    Long classeId = longParam(req, "classeId");
                    TypeInscription type = enumParam(req, "type", TypeInscription.class);
                    attempt(req, "Ajouté au panier", () -> panier.ajouter(etudiantId, classeId, type));
                }
                case "retirer" -> panier.retirer(longParam(req, "etudiantId"));
                case "vider" -> panier.vider();
                case "valider-panier" -> {
                    int ok = panier.valider();
                    int restantes = panier.taille();
                    if (restantes == 0) {
                        flash(req, "success", ok + " inscription(s) enregistrée(s) — à valider ci-dessous");
                    } else {
                        flash(req, "error", ok + " inscription(s) enregistrée(s) ; " + restantes
                                + " ligne(s) en erreur restent dans le panier");
                    }
                }
                case "valider" -> {
                    Long id = longParam(req, "id");
                    attempt(req, "Inscription validée — confirmation envoyée à l'étudiant", () -> inscriptions.valider(id));
                }
                case "valider-toutes" -> {
                    int ok = 0;
                    int erreurs = 0;
                    for (Inscription i : inscriptions.anneeCourante()) {
                        if (i.getStatut() == StatutInscription.EN_ATTENTE) {
                            try {
                                inscriptions.valider(i.getId());
                                ok++;
                            } catch (BusinessException e) {
                                erreurs++;
                            }
                        }
                    }
                    flash(req, erreurs == 0 ? "success" : "error", ok + " inscription(s) validée(s)" + (erreurs > 0 ? ", " + erreurs + " en erreur" : ""));
                }
                case "annuler" -> {
                    Long id = longParam(req, "id");
                    String motif = param(req, "motif");
                    attempt(req, "Inscription annulée", () -> inscriptions.annuler(id, motif));
                }
                case "changer-classe" -> {
                    Long id = longParam(req, "id");
                    Long classeId = longParam(req, "classeId");
                    String motif = param(req, "motif");
                    attempt(req, "Classe modifiée", () -> inscriptions.changerClasse(id, classeId, motif));
                }
                default -> flash(req, "error", "Action inconnue");
            }
        } catch (BusinessException e) {
            flash(req, "error", e.getMessage());
        }
        redirect(req, resp, "/scolarite/inscriptions");
    }
}
