package com.unimanager.web.filter;

import jakarta.servlet.*;
import jakarta.servlet.annotation.WebFilter;

import java.io.IOException;

/** Force l'UTF-8 sur les requêtes/réponses (accents des formulaires français). */
@WebFilter("/*")
public class EncodingFilter implements Filter {
    @Override
    public void doFilter(ServletRequest req, ServletResponse resp, FilterChain chain) throws IOException, ServletException {
        if (req.getCharacterEncoding() == null) {
            req.setCharacterEncoding("UTF-8");
        }
        // pas de charset sur les réponses binaires (photos) ni sur l'API (JAX-RS gère ses types)
        String path = req instanceof jakarta.servlet.http.HttpServletRequest hr
                ? hr.getRequestURI().substring(hr.getContextPath().length()) : "";
        if (!path.startsWith("/api/") && !path.startsWith("/app/photo")) {
            resp.setCharacterEncoding("UTF-8");
        }
        chain.doFilter(req, resp);
    }
}
