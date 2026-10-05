package com.unimanager.web.controller;

import com.unimanager.ejb.service.AuthService;
import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * « Mot de passe oublié » : l'utilisateur saisit son login ou son email et reçoit un lien à usage unique.
 * La réponse est identique que le compte existe ou non (pas d'énumération des comptes).
 */
@WebServlet("/mot-de-passe-oublie")
public class MotDePasseOublieController extends BaseController {
    private static final long serialVersionUID = 1L;

    @Inject
    private AuthService authService;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setAttribute("envoye", req.getParameter("envoye") != null);
        view(req, resp, "mot-de-passe-oublie", "Mot de passe oublié");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        authService.demanderReinitialisation(param(req, "identifiant"));
        redirect(req, resp, "/mot-de-passe-oublie?envoye=1");
    }
}
