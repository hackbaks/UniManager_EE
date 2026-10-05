package com.unimanager.web.controller;

import com.unimanager.ejb.config.ConfigurationSystem;
import com.unimanager.ejb.entity.SessionNote;
import com.unimanager.ejb.exception.BusinessException;
import com.unimanager.ejb.service.DeliberationService;
import com.unimanager.ejb.service.ExportService;
import com.unimanager.ejb.service.NoteService;
import com.unimanager.ejb.service.ReferentielService;
import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * Directeur des Études : délibération automatique (par semestre ou annuelle, session normale ou de
 * rattrapage), validation des résultats, déverrouillage des notes, export Excel.
 */
@WebServlet("/directeur/deliberations")
public class DeliberationController extends BaseController {
    private static final long serialVersionUID = 1L;

    @Inject
    private DeliberationService deliberations;
    @Inject
    private ReferentielService referentiel;
    @Inject
    private NoteService notes;
    @Inject
    private ExportService export;
    @Inject
    private com.unimanager.ejb.service.BulletinService bulletins;
    @Inject
    private ConfigurationSystem config;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setAttribute("classes", referentiel.classes());
        req.setAttribute("annee", config.anneeAcademique());
        req.setAttribute("sessions", SessionNote.values());
        Long classeId = longParam(req, "classeId");
        SessionNote session = enumParam(req, "session", SessionNote.class);
        if (session == null) session = SessionNote.NORMALE;
        int semestre = intParam(req, "semestre", 0);
        req.setAttribute("session", session);
        req.setAttribute("semestre", semestre);
        if (classeId != null) {
            if (param(req, "export") != null || param(req, "zip") != null) {
                try {
                    String base = "deliberation-" + classeId + "-" + session + (semestre > 0 ? "-S" + semestre : "");
                    if (param(req, "zip") != null) {
                        download(resp, bulletins.archiveClasse(classeId, session), "application/zip", "bulletins-" + classeId + "-" + session + ".zip");
                    } else if ("pdf".equals(param(req, "export"))) {
                        download(resp, export.deliberationPdf(classeId, session, semestre), "application/pdf", base + ".pdf");
                    } else {
                        download(resp, export.deliberationXlsx(classeId, session, semestre),
                                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", base + ".xlsx");
                    }
                } catch (BusinessException e) {
                    flash(req, "error", e.getMessage());
                    redirect(req, resp, "/directeur/deliberations?classeId=" + classeId);
                }
                return;
            }
            req.setAttribute("classe", referentiel.trouverClasse(classeId));
            req.setAttribute("semestres", deliberations.semestres(classeId));
            req.setAttribute("resultats", deliberations.deliberer(classeId, session, semestre));
            req.setAttribute("valide", deliberations.estValide(classeId, session));
            req.setAttribute("nonValidees", deliberations.notesNonValidees(classeId, session));
            req.setAttribute("matieres", referentiel.matieresDeClasse(classeId));
        }
        view(req, resp, "directeur/deliberations", "Délibérations");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Long classeId = longParam(req, "classeId");
        String action = param(req, "action");
        SessionNote session = enumParam(req, "session", SessionNote.class);
        if (session == null) session = SessionNote.NORMALE;
        SessionNote s = session;
        if ("deverrouiller".equals(action)) {
            Long matiereId = longParam(req, "matiereId");
            attempt(req, "Notes déverrouillées : l'enseignant peut les modifier", () -> notes.deverrouillerNotes(matiereId, s));
        } else {
            attempt(req, "Résultats validés — bulletins, emails et notifications en cours (asynchrone)",
                    () -> deliberations.valider(classeId, s));
        }
        redirect(req, resp, "/directeur/deliberations?classeId=" + classeId + "&session=" + session);
    }
}
