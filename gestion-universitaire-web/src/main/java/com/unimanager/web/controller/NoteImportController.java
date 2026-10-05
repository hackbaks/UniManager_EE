package com.unimanager.web.controller;

import com.unimanager.ejb.entity.SessionNote;
import com.unimanager.ejb.exception.BusinessException;
import com.unimanager.ejb.service.NoteService;
import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.Part;

import java.io.IOException;
import java.io.InputStream;

/** Enseignant : import d'un classeur Excel de notes (le jeton CSRF est passé dans l'URL du formulaire multipart). */
@WebServlet("/enseignant/notes/import")
@MultipartConfig(maxFileSize = 2_000_000, maxRequestSize = 2_100_000)
public class NoteImportController extends BaseController {
    private static final long serialVersionUID = 1L;

    @Inject
    private NoteService service;

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Long matiereId = longParam(req, "matiereId");
        SessionNote session = enumParam(req, "session", SessionNote.class);
        if (session == null) session = SessionNote.NORMALE;
        try {
            Part part = req.getPart("classeur");
            byte[] data;
            try (InputStream in = part.getInputStream()) {
                data = in.readAllBytes();
            }
            NoteService.ImportResultat r = service.importerNotes(matiereId, session, data);
            if (r.getErreurs().isEmpty()) {
                flash(req, "success", r.getImportees() + " note(s) importée(s) depuis Excel");
            } else {
                String detail = String.join(" | ", r.getErreurs().stream().limit(8).toList());
                flash(req, "error", "Import annulé (" + r.getErreurs().size() + " erreur(s)) : " + detail);
            }
        } catch (BusinessException e) {
            flash(req, "error", e.getMessage());
        } catch (IllegalStateException | NullPointerException e) {
            flash(req, "error", "Fichier manquant ou trop volumineux (2 Mo max)");
        }
        redirect(req, resp, "/enseignant/notes?matiereId=" + matiereId + "&session=" + session);
    }
}
