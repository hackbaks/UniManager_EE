package com.unimanager.web.controller.api;

import com.unimanager.ejb.entity.Inscription;
import com.unimanager.ejb.entity.TypeInscription;
import com.unimanager.ejb.service.InscriptionService;
import com.unimanager.web.controller.api.dto.InscriptionDTO;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;

import java.util.List;
import java.util.stream.Collectors;

/** /api/inscriptions : consultation, inscription (en attente) et validation. */
@Path("/inscriptions")
@RequestScoped
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class InscriptionResource {

    @Inject
    private InscriptionService service;

    @Context
    private UriInfo uriInfo;

    @GET
    public List<InscriptionDTO> lister(@QueryParam("etudiantId") Long etudiantId) {
        List<Inscription> l = etudiantId == null ? service.anneeCourante() : service.parEtudiant(etudiantId);
        return l.stream().map(InscriptionDTO::from).collect(Collectors.toList());
    }

    @POST
    public Response inscrire(InscriptionDTO body) {
        if (body == null || body.etudiantId == null || body.classeId == null) {
            throw new BadRequestException("etudiantId et classeId sont requis");
        }
        TypeInscription type;
        try {
            type = body.type == null ? TypeInscription.INSCRIPTION : TypeInscription.valueOf(body.type);
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("type invalide (INSCRIPTION ou REINSCRIPTION)");
        }
        Inscription i = service.inscrire(body.etudiantId, body.classeId, type);
        return Response.created(uriInfo.getAbsolutePathBuilder().path(String.valueOf(i.getId())).build())
                .entity(InscriptionDTO.from(i)).build();
    }

    @POST
    @Path("/{id}/valider")
    public InscriptionDTO valider(@PathParam("id") Long id) {
        return InscriptionDTO.from(service.valider(id));
    }
}
