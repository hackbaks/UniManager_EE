package com.unimanager.web.controller.api;

import com.unimanager.ejb.exception.BusinessException;
import jakarta.ejb.EJBAccessException;
import jakarta.validation.ConstraintViolationException;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.SecurityContext;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

import java.util.Map;

/** Traduit les exceptions du modèle en réponses HTTP JSON. */
public final class ApiExceptionMappers {

    private ApiExceptionMappers() {
    }

    private static Response json(Response.Status status, String message) {
        return Response.status(status).type(MediaType.APPLICATION_JSON).entity(Map.of("message", message)).build();
    }

    @Provider
    public static class Business implements ExceptionMapper<BusinessException> {
        @Override
        public Response toResponse(BusinessException e) {
            return json(Response.Status.BAD_REQUEST, e.getMessage());
        }
    }

    @Provider
    public static class Refuse implements ExceptionMapper<com.unimanager.ejb.exception.AccesRefuseException> {
        @Override
        public Response toResponse(com.unimanager.ejb.exception.AccesRefuseException e) {
            return json(Response.Status.FORBIDDEN, e.getMessage());
        }
    }

    @Provider
    public static class Access implements ExceptionMapper<EJBAccessException> {
        @Context
        private SecurityContext security;

        @Override
        public Response toResponse(EJBAccessException e) {
            return security.getUserPrincipal() == null
                    ? json(Response.Status.UNAUTHORIZED, "Authentification requise")
                    : json(Response.Status.FORBIDDEN, "Accès refusé");
        }
    }

    @Provider
    public static class Validation implements ExceptionMapper<ConstraintViolationException> {
        @Override
        public Response toResponse(ConstraintViolationException e) {
            return json(Response.Status.BAD_REQUEST, e.getMessage());
        }
    }
}
