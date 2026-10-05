package com.unimanager.web.controller.api;

import com.unimanager.ejb.service.NoteService;
import com.unimanager.web.controller.api.dto.NoteDTO;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import java.util.List;
import java.util.stream.Collectors;

/** POST /api/notes (enseignant) ; GET /api/notes/{etudiant}. */
@Path("/notes")
@RequestScoped
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class NoteResource {

    @Inject
    private NoteService service;

    @POST
    public Response saisir(NoteDTO body) {
        if (body == null || body.matiereId == null || body.etudiantId == null || body.valeur == null) {
            throw new BadRequestException("matiereId, etudiantId et valeur sont requis");
        }
        com.unimanager.ejb.entity.SessionNote session;
        try {
            session = body.session == null ? com.unimanager.ejb.entity.SessionNote.NORMALE
                    : com.unimanager.ejb.entity.SessionNote.valueOf(body.session);
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("session invalide (NORMALE ou RATTRAPAGE)");
        }
        NoteDTO saved = NoteDTO.from(service.saisir(body.matiereId, body.etudiantId, body.valeur, session));
        return Response.status(Response.Status.CREATED).entity(saved).build();
    }

    @GET
    @Path("/{etudiant}")
    public List<NoteDTO> notesDe(@PathParam("etudiant") Long etudiantId) {
        return service.notesDeEtudiant(etudiantId).stream().map(NoteDTO::from).collect(Collectors.toList());
    }
}
