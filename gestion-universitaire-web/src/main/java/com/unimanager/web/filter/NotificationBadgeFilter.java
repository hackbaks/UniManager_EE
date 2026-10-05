package com.unimanager.web.filter;

import com.unimanager.ejb.service.NotificationInterneService;
import jakarta.inject.Inject;
import jakarta.servlet.*;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;

import java.io.IOException;
import java.util.logging.Level;
import java.util.logging.Logger;

/** Expose le nombre de notifications non lues aux pages HTML (pastille du menu). */
@WebFilter("/*")
public class NotificationBadgeFilter implements Filter {

    private static final Logger LOG = Logger.getLogger(NotificationBadgeFilter.class.getName());

    @Inject
    private NotificationInterneService notifications;

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain) throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        String path = req.getRequestURI().substring(req.getContextPath().length());
        if ("GET".equals(req.getMethod()) && req.getUserPrincipal() != null && !path.startsWith("/api/")
                && !path.startsWith("/static/") && !path.startsWith("/app/photo")) {
            try {
                req.setAttribute("nbNotifications", notifications.nombreNonLues());
            } catch (RuntimeException e) {
                LOG.log(Level.FINE, "Compteur de notifications indisponible", e);
            }
        }
        chain.doFilter(request, response);
    }
}
