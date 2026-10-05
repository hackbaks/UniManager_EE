package com.unimanager.web.filter;

import jakarta.servlet.*;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.Set;

/**
 * Protection CSRF.
 * - Pages HTML : jeton de session ("csrfToken") à renvoyer dans le champ caché "_csrf" de chaque POST.
 * - API REST : les requêtes qui modifient des données doivent porter l'en-tête X-Requested-With
 *   (un site tiers ne peut pas l'ajouter sans autorisation CORS). Seul le login en est dispensé.
 */
@WebFilter("/*")
public class CsrfFilter implements Filter {

    private static final Set<String> SAFE = Set.of("GET", "HEAD", "OPTIONS");
    private static final SecureRandom RANDOM = new SecureRandom();

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain) throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;
        String path = req.getRequestURI().substring(req.getContextPath().length());

        if (path.startsWith("/api/")) {
            if (!SAFE.contains(req.getMethod()) && !path.equals("/api/auth/login")
                    && req.getHeader("X-Requested-With") == null) {
                resp.sendError(HttpServletResponse.SC_FORBIDDEN, "En-tête X-Requested-With requis");
                return;
            }
            chain.doFilter(request, response);
            return;
        }

        HttpSession session = req.getSession(true);
        String token = (String) session.getAttribute("csrfToken");
        if (token == null) {
            byte[] b = new byte[24];
            RANDOM.nextBytes(b);
            token = HexFormat.of().formatHex(b);
            session.setAttribute("csrfToken", token);
        }
        if (!SAFE.contains(req.getMethod()) && !path.equals("/login")) {
            String sent = req.getParameter("_csrf");
            if (sent == null || !MessageDigest.isEqual(sent.getBytes(StandardCharsets.UTF_8), token.getBytes(StandardCharsets.UTF_8))) {
                resp.sendError(HttpServletResponse.SC_FORBIDDEN, "Jeton CSRF invalide ou expiré");
                return;
            }
        }
        chain.doFilter(request, response);
    }
}
