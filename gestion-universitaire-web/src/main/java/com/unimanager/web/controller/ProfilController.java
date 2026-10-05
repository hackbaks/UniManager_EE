package com.unimanager.web.controller;

import com.unimanager.ejb.service.AuthService;
import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

@WebServlet("/app/profil")
public class ProfilController extends BaseController {
    private static final long serialVersionUID = 1L;

    @Inject
    private AuthService authService;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setAttribute("profil", authService.profil(req.getRemoteUser()));
        view(req, resp, "profil", "Mon profil");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String nouveau = req.getParameter("nouveau");
        if (nouveau == null || !nouveau.equals(req.getParameter("confirmation"))) {
            flash(req, "error", "La confirmation ne correspond pas au nouveau mot de passe");
        } else {
            attempt(req, "Mot de passe modifié", () -> authService.changerMotDePasse(req.getParameter("ancien"), nouveau));
        }
        redirect(req, resp, "/app/profil");
    }
}
