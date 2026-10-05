package com.unimanager.web.controller;

import com.unimanager.ejb.config.ConfigurationSystem;
import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.Map;

/** Administration : paramétrage système (année académique, frais, seuil...). */
@WebServlet("/admin/parametres")
public class ParametreController extends BaseController {
    private static final long serialVersionUID = 1L;

    @Inject
    private ConfigurationSystem config;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setAttribute("parametres", config.tous());
        view(req, resp, "admin/parametres", "Paramètres système");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Map<String, String> actuels = config.tous();
        attempt(req, "Paramètres enregistrés", () -> {
            for (String cle : actuels.keySet()) {
                String v = param(req, cle);
                if (v != null && !v.equals(actuels.get(cle))) {
                    config.definir(cle, v);
                }
            }
        });
        redirect(req, resp, "/admin/parametres");
    }
}
