package com.unimanager.web.controller.api;

import com.unimanager.ejb.dto.CritereRecherche;
import com.unimanager.ejb.entity.Etudiant;
import com.unimanager.ejb.service.EtudiantService;
import com.unimanager.web.controller.api.dto.EtudiantDTO;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import jakarta.ws.rs.core.Context;

import java.net.URI;
import java.util.List;
import java.util.stream.Collectors;

/** /api/etudiants — les droits sont appliqués par @RolesAllowed sur EtudiantService. */
@Path("/etudiants")
@RequestScoped
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class EtudiantResource {

    @Inject
    private EtudiantService service;

    @Context
    private UriInfo uriInfo;

    @GET
    public List<EtudiantDTO> lister(@QueryParam("q") String q, @QueryParam("filiereId") Long filiereId,
                                    @QueryParam("classeId") Long classeId, @QueryParam("annee") String annee,
                                    @QueryParam("statut") String statut, @QueryParam("archives") boolean archives) {
        CritereRecherche c = new CritereRecherche();
        c.setQ(q);
        c.setFiliereId(filiereId);
        c.setClasseId(classeId);
        c.setAnnee(annee);
        c.setInclureArchives(archives);
        try {
            c.setStatutInscription(statut == null || statut.isBlank() ? null : CritereRecherche.StatutRecherche.valueOf(statut));
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("statut invalide (INSCRIT, EN_ATTENTE ou NON_INSCRIT)");
        }
        return service.rechercher(c).stream().map(EtudiantDTO::from).collect(Collectors.toList());
    }

    @GET
    @Path("/{id}")
    public EtudiantDTO trouver(@PathParam("id") Long id) {
        return EtudiantDTO.from(service.trouver(id));
    }

    @POST
    public Response creer(EtudiantDTO body) {
        Etudiant e = service.creer(body.toEntity());
        URI location = uriInfo.getAbsolutePathBuilder().path(String.valueOf(e.getId())).build();
        return Response.created(location).entity(EtudiantDTO.from(e)).build();
    }

    @PUT
    @Path("/{id}")
    public EtudiantDTO modifier(@PathParam("id") Long id, EtudiantDTO body) {
        return EtudiantDTO.from(service.modifier(id, body.toEntity()));
    }

    @DELETE
    @Path("/{id}")
    public Response supprimer(@PathParam("id") Long id) {
        service.supprimer(id);
        return Response.noContent().build();
    }

    @POST
    @Path("/{id}/valider")
    public EtudiantDTO valider(@PathParam("id") Long id) {
        return EtudiantDTO.from(service.valider(id));
    }

    @POST
    @Path("/{id}/archiver")
    public Response archiver(@PathParam("id") Long id) {
        service.archiver(id);
        return Response.noContent().build();
    }

    @POST
    @Path("/{id}/rejeter")
    public EtudiantDTO rejeter(@PathParam("id") Long id) {
        return EtudiantDTO.from(service.rejeter(id));
    }
}
