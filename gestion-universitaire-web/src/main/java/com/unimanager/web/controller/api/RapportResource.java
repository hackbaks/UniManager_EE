package com.unimanager.web.controller.api;

import com.unimanager.ejb.dto.Rapport;
import com.unimanager.ejb.dto.RapportType;
import com.unimanager.ejb.service.RapportService;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.Response;

import java.util.LinkedHashMap;
import java.util.Map;

/** GET /api/rapports/{type}?classeId=&annee=&format=json|pdf|xlsx — les droits dépendent du type de rapport. */
@Path("/rapports")
@RequestScoped
public class RapportResource {

    @Inject
    private RapportService service;

    @GET
    @Path("/{type}")
    @Produces({"application/json", "application/pdf", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"})
    public Response generer(@PathParam("type") String type, @QueryParam("classeId") Long classeId,
                            @QueryParam("annee") String annee, @QueryParam("format") @DefaultValue("json") String format) {
        RapportType t;
        try {
            t = RapportType.valueOf(type.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new NotFoundException("Rapport inconnu : " + type);
        }
        switch (format) {
            case "pdf":
                return Response.ok(service.exporterPdf(t, classeId, annee), "application/pdf")
                        .header("Content-Disposition", "attachment; filename=\"rapport-" + type.toLowerCase() + ".pdf\"").build();
            case "xlsx":
                return Response.ok(service.exporterXlsx(t, classeId, annee), "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
                        .header("Content-Disposition", "attachment; filename=\"rapport-" + type.toLowerCase() + ".xlsx\"").build();
            case "json":
                Rapport r = service.generer(t, classeId, annee);
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("type", t.name());
                m.put("titre", r.getTitre());
                m.put("colonnes", r.getColonnes());
                m.put("lignes", r.getLignes());
                return Response.ok(m, "application/json").build();
            default:
                throw new BadRequestException("format invalide (json, pdf ou xlsx)");
        }
    }
}
