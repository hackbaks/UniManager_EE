package com.unimanager.web.controller;

import com.unimanager.ejb.entity.SessionNote;
import com.unimanager.ejb.exception.BusinessException;
import com.unimanager.ejb.service.NoteService;
import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

/** Enseignant : saisie, modification et validation des notes de ses matières (sessions normale et rattrapage). */
@WebServlet("/enseignant/notes")
public class NoteController extends BaseController {
    private static final long serialVersionUID = 1L;

    @Inject
    private NoteService service;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setAttribute("matieres", service.mesMatieres());
        req.setAttribute("sessions", SessionNote.values());
        SessionNote session = enumParam(req, "session", SessionNote.class);
        if (session == null) session = SessionNote.NORMALE;
        req.setAttribute("session", session);
        Long matiereId = longParam(req, "matiereId");
        if (matiereId != null) {
            req.setAttribute("matiereId", matiereId);
            if (param(req, "modele") != null) {
                download(resp, service.modeleImport(matiereId, session),
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", "notes-" + session.name().toLowerCase() + ".xlsx");
                return;
            }
            req.setAttribute("etudiants", service.etudiantsDeMatiere(matiereId, session));
            Map<Long, com.unimanager.ejb.entity.Note> notes = service.notesDeMatiere(matiereId, session);
            req.setAttribute("notes", notes);
            req.setAttribute("toutesValidees", !notes.isEmpty() && notes.values().stream().allMatch(com.unimanager.ejb.entity.Note::isValide));
        }
        view(req, resp, "enseignant/notes", "Saisie des notes");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Long matiereId = longParam(req, "matiereId");
        SessionNote session = enumParam(req, "session", SessionNote.class);
        if (session == null) session = SessionNote.NORMALE;
        SessionNote s = session;
        try {
            if ("valider".equals(param(req, "action"))) {
                attempt(req, "Notes validées : elles ne sont plus modifiables", () -> service.validerNotes(matiereId, s));
            } else {
                Map<Long, BigDecimal> notes = new HashMap<>();
                for (String nom : req.getParameterMap().keySet()) {
                    if (nom.startsWith("note_")) {
                        String v = param(req, nom);
                        if (v != null) {
                            notes.put(Long.valueOf(nom.substring(5)), parseDecimal(v, "note"));
                        }
                    }
                }
                attempt(req, notes.size() + " note(s) enregistrée(s)", () -> service.saisirLot(matiereId, notes, s));
            }
        } catch (NumberFormatException | BusinessException e) {
            flash(req, "error", e instanceof NumberFormatException ? "Paramètre invalide" : e.getMessage());
        }
        redirect(req, resp, "/enseignant/notes?matiereId=" + matiereId + "&session=" + session);
    }
}
