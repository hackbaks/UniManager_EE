package com.unimanager.web.controller;

import com.unimanager.ejb.exception.BusinessException;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

/**
 * Base des contrôleurs MVC : un contrôleur lit la requête, appelle le modèle (EJB),
 * dépose le résultat en attributs de requête et délègue l'affichage à une vue JSP.
 */
public abstract class BaseController extends HttpServlet {
    private static final long serialVersionUID = 1L;

    /** Affiche une vue : /WEB-INF/views/{nom}.jsp */
    protected void view(HttpServletRequest req, HttpServletResponse resp, String nom, String titre)
            throws ServletException, IOException {
        req.setAttribute("titre", titre);
        req.getRequestDispatcher("/WEB-INF/views/" + nom + ".jsp").forward(req, resp);
    }

    protected void redirect(HttpServletRequest req, HttpServletResponse resp, String chemin) throws IOException {
        resp.sendRedirect(req.getContextPath() + chemin);
    }

    /** Message affiché une fois dans la page suivante. type : success | error | info */
    protected void flash(HttpServletRequest req, String type, String message) {
        req.getSession().setAttribute("flash", new String[]{type, message});
    }

    /** Exécute une action du modèle ; une erreur métier devient un message d'erreur. @return true si succès */
    protected boolean attempt(HttpServletRequest req, String messageSucces, Runnable action) {
        try {
            action.run();
            if (messageSucces != null) {
                flash(req, "success", messageSucces);
            }
            return true;
        } catch (BusinessException e) {
            flash(req, "error", e.getMessage());
            return false;
        }
    }

    protected static String param(HttpServletRequest req, String nom) {
        String v = req.getParameter(nom);
        return v == null || v.isBlank() ? null : v.trim();
    }

    protected static Long longParam(HttpServletRequest req, String nom) {
        String v = param(req, nom);
        if (v == null) return null;
        try {
            return Long.valueOf(v);
        } catch (NumberFormatException e) {
            throw new BusinessException("Paramètre invalide : " + nom);
        }
    }

    protected static int intParam(HttpServletRequest req, String nom, int defaut) {
        String v = param(req, nom);
        if (v == null) return defaut;
        try {
            return Integer.parseInt(v);
        } catch (NumberFormatException e) {
            throw new BusinessException("Paramètre invalide : " + nom);
        }
    }

    /** Accepte la virgule ou le point comme séparateur décimal. */
    protected static BigDecimal decimalParam(HttpServletRequest req, String nom) {
        return parseDecimal(param(req, nom), nom);
    }

    protected static BigDecimal parseDecimal(String v, String nom) {
        if (v == null) return null;
        try {
            return new BigDecimal(v.replace(',', '.').replace(" ", ""));
        } catch (NumberFormatException e) {
            throw new BusinessException("Nombre invalide pour " + nom + " : " + v);
        }
    }

    protected static LocalDate dateParam(HttpServletRequest req, String nom) {
        String v = param(req, nom);
        if (v == null) return null;
        try {
            return LocalDate.parse(v);
        } catch (DateTimeParseException e) {
            throw new BusinessException("Date invalide pour " + nom);
        }
    }

    protected static <E extends Enum<E>> E enumParam(HttpServletRequest req, String nom, Class<E> type) {
        String v = param(req, nom);
        if (v == null) return null;
        try {
            return Enum.valueOf(type, v);
        } catch (IllegalArgumentException e) {
            throw new BusinessException("Valeur invalide pour " + nom);
        }
    }

    protected void download(HttpServletResponse resp, byte[] contenu, String type, String nomFichier) throws IOException {
        resp.setContentType(type);
        resp.setHeader("Content-Disposition", "attachment; filename*=UTF-8''"
                + URLEncoder.encode(nomFichier, StandardCharsets.UTF_8).replace("+", "%20"));
        resp.setContentLength(contenu.length);
        resp.getOutputStream().write(contenu);
    }

    protected static String enc(String s) {
        return URLEncoder.encode(s == null ? "" : s, StandardCharsets.UTF_8);
    }
}
