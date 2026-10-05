package com.unimanager.web.controller;

import com.unimanager.ejb.service.EnseignantService;
import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** Enseignant : ses cours et les classes qui lui sont attribuées. */
@WebServlet("/enseignant/cours")
public class CoursController extends BaseController {
    private static final long serialVersionUID = 1L;

    @Inject
    private EnseignantService service;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setAttribute("cours", service.mesCours());
        req.setAttribute("classes", service.mesClasses());
        view(req, resp, "enseignant/cours", "Mes cours et mes classes");
    }
}
