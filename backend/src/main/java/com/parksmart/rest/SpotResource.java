package com.parksmart.rest;

import com.parksmart.dto.SpotDto;
import com.parksmart.dto.SpotRequest;
import com.parksmart.model.Role;
import com.parksmart.security.Secured;
import com.parksmart.service.SpotService;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;

import java.util.List;

/** Ressource REST des places de parking (/api/spots). */
@Path("spots")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class SpotResource {

    @Inject
    private SpotService spotService;

    /** GET /api/spots?parkingId=1&type=ELECTRIQUE&status=EN_SERVICE */
    @GET
    public List<SpotDto> list(@QueryParam("parkingId") Long parkingId, @QueryParam("type") String type,
                              @QueryParam("status") String status) {
        return spotService.list(parkingId, type, status);
    }

    @GET
    @Path("{id}")
    public SpotDto get(@PathParam("id") Long id) {
        return spotService.get(id);
    }

    @POST
    @Secured(Role.ADMIN)
    public Response create(SpotRequest request, @Context UriInfo uri) {
        SpotDto created = spotService.create(request);
        return Response.created(uri.getAbsolutePathBuilder().path(String.valueOf(created.id())).build())
                .entity(created).build();
    }

    @PUT
    @Path("{id}")
    @Secured(Role.ADMIN)
    public SpotDto update(@PathParam("id") Long id, SpotRequest request) {
        return spotService.update(id, request);
    }

    @DELETE
    @Path("{id}")
    @Secured(Role.ADMIN)
    public Response delete(@PathParam("id") Long id) {
        spotService.delete(id);
        return Response.noContent().build();
    }
}
