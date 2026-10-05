package com.unimanager.web.controller;

import com.unimanager.ejb.service.ReferentielService;
import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** Directeur des Études : filières, classes, UE, matières, affectation des enseignants. */
@WebServlet("/directeur/referentiel")
public class ReferentielController extends BaseController {
    private static final long serialVersionUID = 1L;

    @Inject
    private ReferentielService service;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setAttribute("filieres", service.filieres());
        req.setAttribute("niveaux", service.niveaux());
        req.setAttribute("effectifs", service.effectifs());
        req.setAttribute("classes", service.classes());
        req.setAttribute("ues", service.ues());
        req.setAttribute("matieres", service.matieres());
        req.setAttribute("enseignants", service.enseignants());
        view(req, resp, "directeur/referentiel", "Filières, classes, UE et matières");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String action = param(req, "action");
        if (action == null) action = "";
        try {
            switch (action) {
                case "filiere" -> attempt(req, "Filière créée", () -> service.creerFiliere(param(req, "code"), param(req, "libelle")));
                case "classe-suivante" -> {
                    Long classeId = longParam(req, "classeId");
                    Long suivanteId = longParam(req, "suivanteId");
                    attempt(req, "Classe d'accueil des admis enregistrée", () -> service.definirClasseSuivante(classeId, suivanteId));
                }
                case "niveau" -> attempt(req, "Niveau créé", () -> service.creerNiveau(param(req, "code"), param(req, "libelle"), intParam(req, "ordre", 1)));
                case "classe" -> {
                    Long filiereId = longParam(req, "filiereId");
                    Long niveauId = longParam(req, "niveauId");
                    var fraisIns = decimalParam(req, "fraisInscription");
                    var fraisSco = decimalParam(req, "fraisScolarite");
                    attempt(req, "Classe créée", () -> service.creerClasse(param(req, "code"), param(req, "libelle"), niveauId, filiereId, fraisIns, fraisSco));
                }
                case "ue" -> {
                    int credits = intParam(req, "credits", 0);
                    int semestre = intParam(req, "semestre", 1);
                    Long classeId = longParam(req, "classeId");
                    attempt(req, "UE créée", () -> service.creerUE(param(req, "code"), param(req, "intitule"), credits, semestre, classeId));
                }
                case "matiere" -> {
                    var coef = decimalParam(req, "coefficient");
                    Long ueId = longParam(req, "ueId");
                    Long ensId = longParam(req, "enseignantId");
                    attempt(req, "Matière créée", () -> service.creerMatiere(param(req, "code"), param(req, "intitule"), coef, ueId, ensId));
                }
                case "affecter" -> {
                    Long matiereId = longParam(req, "matiereId");
                    Long ensId = longParam(req, "enseignantId");
                    attempt(req, "Enseignant affecté", () -> service.affecterEnseignant(matiereId, ensId));
                }
                case "supprimer-ue" -> {
                    Long id = longParam(req, "id");
                    attempt(req, "UE supprimée", () -> service.supprimerUE(id));
                }
                case "supprimer-matiere" -> {
                    Long id = longParam(req, "id");
                    attempt(req, "Matière supprimée", () -> service.supprimerMatiere(id));
                }
                default -> flash(req, "error", "Action inconnue");
            }
        } catch (com.unimanager.ejb.exception.BusinessException e) {
            flash(req, "error", e.getMessage());
        }
        redirect(req, resp, "/directeur/referentiel");
    }
}
