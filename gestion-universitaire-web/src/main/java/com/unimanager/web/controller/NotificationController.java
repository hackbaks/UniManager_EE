package com.unimanager.web.controller;

import com.unimanager.ejb.service.NotificationInterneService;
import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** Notifications internes de l'utilisateur connecté. */
@WebServlet("/app/notifications")
public class NotificationController extends BaseController {
    private static final long serialVersionUID = 1L;

    @Inject
    private NotificationInterneService service;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setAttribute("notifications", service.mesNotifications(100));
        view(req, resp, "notifications", "Mes notifications");
        // marquées lues après affichage : la liste montre encore l'état « non lue » de cette visite
        service.marquerToutesLues();
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        service.marquerToutesLues();
        redirect(req, resp, "/app/notifications");
    }
}
