package com.unimanager.web.controller.api;

import com.unimanager.ejb.service.BulletinService;
import com.unimanager.web.controller.api.dto.BulletinDTO;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import java.util.List;
import java.util.stream.Collectors;

/** GET /api/bulletins/{id} (PDF) ; GET /api/bulletins/{id}/releve (PDF) ; GET /api/bulletins?etudiantId= */
@Path("/bulletins")
@RequestScoped
public class BulletinResource {

    @Inject
    private BulletinService service;

    @GET
    @Produces(MediaType.APPLICATION_JSON)
    public List<BulletinDTO> parEtudiant(@QueryParam("etudiantId") Long etudiantId) {
        if (etudiantId == null) {
            throw new BadRequestException("Paramètre etudiantId requis");
        }
        return service.parEtudiant(etudiantId).stream().map(BulletinDTO::from).collect(Collectors.toList());
    }

    @GET
    @Path("/{id}")
    @Produces("application/pdf")
    public Response bulletin(@PathParam("id") Long id) {
        return Response.ok(service.pdf(id)).header("Content-Disposition", "attachment; filename=\"bulletin-" + id + ".pdf\"").build();
    }

    @GET
    @Path("/{id}/releve")
    @Produces("application/pdf")
    public Response releve(@PathParam("id") Long id) {
        return Response.ok(service.relevePdf(id)).header("Content-Disposition", "attachment; filename=\"releve-" + id + ".pdf\"").build();
    }
}
