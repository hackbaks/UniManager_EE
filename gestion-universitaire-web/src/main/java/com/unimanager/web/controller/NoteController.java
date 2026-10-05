package com.unimanager.web.controller;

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

/** Enseignant : saisie des notes de ses matières et consultation des classes. */
@WebServlet("/enseignant/notes")
public class NoteController extends BaseController {
    private static final long serialVersionUID = 1L;

    @Inject
    private NoteService service;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setAttribute("matieres", service.mesMatieres());
        Long matiereId = longParam(req, "matiereId");
        if (matiereId != null) {
            req.setAttribute("matiereId", matiereId);
            req.setAttribute("etudiants", service.etudiantsDeMatiere(matiereId));
            req.setAttribute("notes", service.notesDeMatiere(matiereId));
        }
        view(req, resp, "enseignant/notes", "Saisie des notes");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Long matiereId = longParam(req, "matiereId");
        try {
            Map<Long, BigDecimal> notes = new HashMap<>();
            for (String nom : req.getParameterMap().keySet()) {
                if (nom.startsWith("note_")) {
                    String v = param(req, nom);
                    if (v != null) {
                        notes.put(Long.valueOf(nom.substring(5)), parseDecimal(v, "note"));
                    }
                }
            }
            attempt(req, notes.size() + " note(s) enregistrée(s)", () -> service.saisirLot(matiereId, notes));
        } catch (NumberFormatException | com.unimanager.ejb.exception.BusinessException e) {
            flash(req, "error", e instanceof NumberFormatException ? "Paramètre invalide" : e.getMessage());
        }
        redirect(req, resp, "/enseignant/notes?matiereId=" + matiereId);
    }
}
