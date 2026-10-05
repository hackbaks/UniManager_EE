package com.unimanager.web.controller.api;

import com.unimanager.ejb.service.EnseignantService;
import com.unimanager.web.controller.api.dto.EnseignantDTO;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

import java.util.List;
import java.util.stream.Collectors;

/** GET /api/enseignants (Directeur, Administrateur). */
@Path("/enseignants")
@RequestScoped
@Produces(MediaType.APPLICATION_JSON)
public class EnseignantResource {

    @Inject
    private EnseignantService service;

    @GET
    public List<EnseignantDTO> lister() {
        return service.lister().stream().map(EnseignantDTO::from).collect(Collectors.toList());
    }
}
