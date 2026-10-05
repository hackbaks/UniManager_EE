package com.unimanager.web.controller;

import com.unimanager.ejb.config.ConfigurationSystem;
import com.unimanager.ejb.dto.CritereRecherche;
import com.unimanager.ejb.entity.Etudiant;
import com.unimanager.ejb.entity.Sexe;
import com.unimanager.ejb.service.EtudiantService;
import com.unimanager.ejb.service.ReferentielService;
import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** Service Inscription : dossiers étudiants (création, modification, recherche avancée, archivage, validation). */
@WebServlet("/scolarite/etudiants")
public class EtudiantController extends BaseController {
    private static final long serialVersionUID = 1L;

    @Inject
    private EtudiantService service;
    @Inject
    private ReferentielService referentiel;
    @Inject
    private ConfigurationSystem config;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        CritereRecherche c = new CritereRecherche();
        c.setQ(param(req, "q"));
        c.setFiliereId(longParam(req, "filiereId"));
        c.setClasseId(longParam(req, "classeId"));
        c.setAnnee(param(req, "annee"));
        c.setStatutInscription(enumParam(req, "statutInscription", CritereRecherche.StatutRecherche.class));
        c.setInclureArchives(param(req, "archives") != null);
        req.setAttribute("critere", c);
        req.setAttribute("annee", c.getAnnee() == null ? config.anneeAcademique() : c.getAnnee());
        var page = service.rechercherPage(c, intParam(req, "page", 1), 20);
        req.setAttribute("etudiants", page.getElements());
        req.setAttribute("page", page);
        StringBuilder qs = new StringBuilder();
        for (String nom : new String[]{"q", "filiereId", "classeId", "annee", "statutInscription", "archives"}) {
            String v = param(req, nom);
            if (v != null) qs.append('&').append(nom).append('=').append(enc(v));
        }
        req.setAttribute("filtresQs", qs.toString());
        req.setAttribute("filieres", referentiel.filieres());
        req.setAttribute("classes", referentiel.classes());
        req.setAttribute("statuts", CritereRecherche.StatutRecherche.values());
        req.setAttribute("sexes", Sexe.values());
        Long editId = longParam(req, "edit");
        if (editId != null) {
            req.setAttribute("edition", service.trouver(editId));
        }
        view(req, resp, "scolarite/etudiants", "Dossiers étudiants");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String action = param(req, "action");
        if (action == null) action = "";
        Long id = longParam(req, "id");
        switch (action) {
            case "creer" -> attempt(req, "Dossier créé (en attente de validation)", () -> service.creer(lire(req)));
            case "modifier" -> attempt(req, "Dossier modifié", () -> service.modifier(id, lire(req)));
            case "valider" -> attempt(req, "Dossier validé — compte créé et identifiants envoyés par email", () -> service.valider(id));
            case "rejeter" -> attempt(req, "Dossier rejeté", () -> service.rejeter(id));
            case "archiver" -> attempt(req, "Étudiant archivé", () -> service.archiver(id));
            case "restaurer" -> attempt(req, "Étudiant restauré", () -> service.restaurer(id));
            case "supprimer" -> attempt(req, "Dossier supprimé", () -> service.supprimer(id));
            default -> flash(req, "error", "Action inconnue");
        }
        redirect(req, resp, "/scolarite/etudiants");
    }

    private Etudiant lire(HttpServletRequest req) {
        Etudiant e = new Etudiant();
        e.setNom(param(req, "nom"));
        e.setPrenom(param(req, "prenom"));
        e.setEmail(param(req, "email"));
        e.setTelephone(param(req, "telephone"));
        e.setAdresse(param(req, "adresse"));
        e.setSexe(enumParam(req, "sexe", Sexe.class));
        e.setDateNaissance(dateParam(req, "dateNaissance"));
        return e;
    }
}
