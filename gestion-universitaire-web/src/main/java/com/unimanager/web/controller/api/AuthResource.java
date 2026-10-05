package com.unimanager.web.controller.api;

import com.unimanager.ejb.entity.Role;
import com.unimanager.ejb.entity.Utilisateur;
import com.unimanager.ejb.service.AuthService;
import com.unimanager.web.controller.api.dto.LoginRequest;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeSet;

/** POST /api/auth/login, POST /api/auth/logout, GET /api/auth/me — session portée par le cookie JSESSIONID. */
@Path("/auth")
@RequestScoped
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class AuthResource {

    @Inject
    private AuthService authService;

    @Context
    private HttpServletRequest request;

    @POST
    @Path("/login")
    public Response login(LoginRequest body) {
        if (body == null || body.login == null || body.motDePasse == null) {
            return Response.status(Response.Status.BAD_REQUEST).entity(Map.of("message", "login et motDePasse requis")).build();
        }
        long minutes = authService.minutesVerrouillage(body.login);
        if (minutes > 0) {
            return Response.status(423).entity(Map.of("message", "Compte verrouillé pour " + minutes + " minute(s)")).build();
        }
        HttpSession old = request.getSession(false);
        if (old != null) {
            old.invalidate();
        }
        request.getSession(true);
        try {
            request.login(body.login, body.motDePasse);
        } catch (ServletException e) {
            authService.enregistrerEchec(body.login);
            return Response.status(Response.Status.UNAUTHORIZED).entity(Map.of("message", "Identifiants invalides")).build();
        }
        return Response.ok(profil(authService.enregistrerConnexion(body.login))).build();
    }

    @POST
    @Path("/logout")
    public Response logout() throws ServletException {
        String login = request.getRemoteUser();
        if (login != null) {
            authService.enregistrerDeconnexion(login);
        }
        request.logout();
        HttpSession s = request.getSession(false);
        if (s != null) {
            s.invalidate();
        }
        return Response.noContent().build();
    }

    @GET
    @Path("/me")
    public Response me() {
        if (request.getUserPrincipal() == null) {
            return Response.status(Response.Status.UNAUTHORIZED).entity(Map.of("message", "Non authentifié")).build();
        }
        return Response.ok(profil(authService.profil(request.getRemoteUser()))).build();
    }

    private Map<String, Object> profil(Utilisateur u) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("login", u.getLogin());
        m.put("nomComplet", u.getNomComplet());
        m.put("email", u.getEmail());
        TreeSet<String> roles = new TreeSet<>();
        for (Role r : u.getRoles()) roles.add(r.getCode());
        m.put("roles", roles);
        return m;
    }
}
