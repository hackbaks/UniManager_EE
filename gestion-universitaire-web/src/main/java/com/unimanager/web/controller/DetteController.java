package com.unimanager.web.controller;

import com.unimanager.ejb.service.DetteService;
import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** Directeur des Études : solde une dette UE depuis la fiche de l'étudiant. */
@WebServlet("/directeur/dettes")
public class DetteController extends BaseController {
    private static final long serialVersionUID = 1L;

    @Inject
    private DetteService service;

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Long id = longParam(req, "id");
        attempt(req, "Dette soldée", () -> service.solder(id));
        redirect(req, resp, "/app/etudiant?id=" + longParam(req, "etudiantId"));
    }
}
