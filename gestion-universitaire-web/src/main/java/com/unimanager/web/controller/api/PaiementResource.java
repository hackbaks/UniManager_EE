package com.unimanager.web.controller.api;

import com.unimanager.ejb.entity.ModePaiement;
import com.unimanager.ejb.entity.MotifPaiement;
import com.unimanager.ejb.entity.Paiement;
import com.unimanager.ejb.service.PaiementService;
import com.unimanager.web.controller.api.dto.PaiementDTO;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;

import java.util.List;
import java.util.stream.Collectors;

/** POST /api/paiements ; GET /api/paiements/{id} ; GET /api/paiements/{id}/recu (PDF) ; GET /api/paiements?etudiantId= */
@Path("/paiements")
@RequestScoped
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class PaiementResource {

    @Inject
    private PaiementService service;

    @Context
    private UriInfo uriInfo;

    @POST
    public Response enregistrer(PaiementDTO body) {
        if (body == null || body.etudiantId == null || body.montant == null) {
            throw new BadRequestException("etudiantId et montant sont requis");
        }
        try {
            Paiement p = service.enregistrer(body.etudiantId, body.montant,
                    body.motif == null ? MotifPaiement.SCOLARITE : MotifPaiement.valueOf(body.motif),
                    body.mode == null ? ModePaiement.ESPECES : ModePaiement.valueOf(body.mode));
            return Response.created(uriInfo.getAbsolutePathBuilder().path(String.valueOf(p.getId())).build())
                    .entity(PaiementDTO.from(p)).build();
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("motif ou mode invalide");
        }
    }

    @GET
    public List<PaiementDTO> historique(@QueryParam("etudiantId") Long etudiantId) {
        if (etudiantId == null) {
            throw new BadRequestException("Paramètre etudiantId requis");
        }
        return service.historique(etudiantId).stream().map(PaiementDTO::from).collect(Collectors.toList());
    }

    @GET
    @Path("/{id}")
    public PaiementDTO trouver(@PathParam("id") Long id) {
        return PaiementDTO.from(service.trouver(id));
    }

    @GET
    @Path("/{id}/recu")
    @Produces("application/pdf")
    public Response recu(@PathParam("id") Long id) {
        byte[] pdf = service.recuPdf(id);
        return Response.ok(pdf).header("Content-Disposition", "attachment; filename=\"recu-" + id + ".pdf\"").build();
    }
}
