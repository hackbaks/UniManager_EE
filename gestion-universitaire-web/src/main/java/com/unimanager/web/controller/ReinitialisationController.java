package com.unimanager.web.controller;

import com.unimanager.ejb.exception.BusinessException;
import com.unimanager.ejb.service.AuthService;
import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** Page ouverte par le lien reçu par email : choix du nouveau mot de passe. */
@WebServlet("/reinitialiser")
public class ReinitialisationController extends BaseController {
    private static final long serialVersionUID = 1L;

    @Inject
    private AuthService authService;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String jeton = param(req, "jeton");
        req.setAttribute("jeton", jeton);
        req.setAttribute("valide", authService.jetonValide(jeton));
        view(req, resp, "reinitialiser", "Nouveau mot de passe");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String jeton = param(req, "jeton");
        String nouveau = req.getParameter("nouveau");
        if (nouveau == null || !nouveau.equals(req.getParameter("confirmation"))) {
            flash(req, "error", "La confirmation ne correspond pas au nouveau mot de passe");
            redirect(req, resp, "/reinitialiser?jeton=" + enc(jeton));
            return;
        }
        try {
            authService.reinitialiserAvecJeton(jeton, nouveau);
        } catch (BusinessException e) {
            flash(req, "error", e.getMessage());
            redirect(req, resp, "/reinitialiser?jeton=" + enc(jeton));
            return;
        }
        redirect(req, resp, "/login?reset=1");
    }
}
