package com.unimanager.web.filter;

import jakarta.servlet.*;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** En-têtes de sécurité et interdiction de mettre en cache les pages authentifiées. */
@WebFilter("/*")
public class SecurityHeadersFilter implements Filter {
    @Override
    public void doFilter(ServletRequest req, ServletResponse resp, FilterChain chain) throws IOException, ServletException {
        HttpServletResponse r = (HttpServletResponse) resp;
        HttpServletRequest hr = (HttpServletRequest) req;
        String path = hr.getRequestURI().substring(hr.getContextPath().length());
        r.setHeader("X-Content-Type-Options", "nosniff");
        r.setHeader("X-Frame-Options", "DENY");
        r.setHeader("Referrer-Policy", "same-origin");
        r.setHeader("Content-Security-Policy", "default-src 'self'; style-src 'self' 'unsafe-inline'; frame-ancestors 'none'");
        if (!path.startsWith("/static/")) {
            r.setHeader("Cache-Control", "no-store");
        }
        chain.doFilter(req, resp);
    }
}
