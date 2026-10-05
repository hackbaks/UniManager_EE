package com.unimanager.web.controller;

import com.unimanager.ejb.service.AuditService;
import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

@WebServlet("/admin/audit")
public class AuditController extends BaseController {
    private static final long serialVersionUID = 1L;

    @Inject
    private AuditService audit;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String u = param(req, "u");
        String a = param(req, "a");
        req.setAttribute("filtreUtilisateur", u);
        req.setAttribute("filtreAction", a);
        req.setAttribute("logs", audit.rechercher(u, a, 300));
        view(req, resp, "admin/audit", "Journal d'audit");
    }
}
