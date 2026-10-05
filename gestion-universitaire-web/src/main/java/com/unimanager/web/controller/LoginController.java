package com.unimanager.web.controller;

import com.unimanager.ejb.entity.Utilisateur;
import com.unimanager.ejb.service.AuthService;
import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;

/** Connexion : le mot de passe BCrypt est vérifié par Elytron (jdbc-realm) via request.login(). */
@WebServlet("/login")
public class LoginController extends BaseController {
    private static final long serialVersionUID = 1L;

    @Inject
    private AuthService authService;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        if (req.getUserPrincipal() != null) {
            redirect(req, resp, "/app/dashboard");
            return;
        }
        req.setAttribute("erreur", req.getParameter("error") != null);
        req.setAttribute("verrou", param(req, "locked"));
        req.setAttribute("reinitialise", req.getParameter("reset") != null);
        view(req, resp, "login", "Connexion");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String login = param(req, "login");
        String motDePasse = req.getParameter("motDePasse");
        if (login == null || motDePasse == null || motDePasse.isEmpty()) {
            redirect(req, resp, "/login?error=1");
            return;
        }
        long minutes = authService.minutesVerrouillage(login);
        if (minutes > 0) {
            redirect(req, resp, "/login?locked=" + minutes);
            return;
        }
        // nouvelle session à chaque connexion (anti fixation de session)
        HttpSession ancienne = req.getSession(false);
        if (ancienne != null) {
            ancienne.invalidate();
        }
        req.getSession(true);
        try {
            req.login(login, motDePasse);
        } catch (ServletException e) {
            authService.enregistrerEchec(login);
            long restant = authService.minutesVerrouillage(login);
            redirect(req, resp, restant > 0 ? "/login?locked=" + restant : "/login?error=1");
            return;
        }
        Utilisateur u = authService.enregistrerConnexion(login);
        req.getSession().setAttribute("nomComplet", u.getNomComplet());
        redirect(req, resp, "/app/dashboard");
    }
}
