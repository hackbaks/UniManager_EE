package com.unimanager.web.controller;

import com.unimanager.ejb.entity.EtudiantPhoto;
import com.unimanager.ejb.exception.BusinessException;
import com.unimanager.ejb.service.EtudiantService;
import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.Part;

import java.io.IOException;
import java.io.InputStream;

/**
 * Photos d'identité. GET /app/photo?id= sert l'image (droits contrôlés par le service) ;
 * POST /app/photo (multipart) enregistre ou supprime la photo (Service Inscription).
 * Le jeton CSRF est passé dans l'URL du formulaire (le corps multipart n'est pas lu par le filtre).
 */
@WebServlet("/app/photo")
@MultipartConfig(maxFileSize = EtudiantService.PHOTO_TAILLE_MAX + 1024, maxRequestSize = EtudiantService.PHOTO_TAILLE_MAX + 4096)
public class PhotoController extends BaseController {
    private static final long serialVersionUID = 1L;

    @Inject
    private EtudiantService service;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        try {
            EtudiantPhoto p = service.photo(longParam(req, "id"));
            resp.setContentType(p.getContentType());
            resp.setHeader("Cache-Control", "private, max-age=60");
            resp.setContentLength(p.getContenu().length);
            resp.getOutputStream().write(p.getContenu());
        } catch (BusinessException e) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Long id = longParam(req, "id");
        try {
            if ("supprimer".equals(param(req, "action"))) {
                service.supprimerPhoto(id);
                flash(req, "success", "Photo supprimée");
            } else {
                Part part = req.getPart("photo");
                byte[] data = new byte[0];
                if (part != null) {
                    try (InputStream in = part.getInputStream()) {
                        data = in.readNBytes(EtudiantService.PHOTO_TAILLE_MAX + 1);
                    }
                }
                service.definirPhoto(id, data);
                flash(req, "success", "Photo enregistrée");
            }
        } catch (BusinessException e) {
            flash(req, "error", e.getMessage());
        } catch (IllegalStateException e) {
            flash(req, "error", "La photo ne doit pas dépasser 1 Mo");
        }
        redirect(req, resp, "/app/etudiant?id=" + id);
    }
}
