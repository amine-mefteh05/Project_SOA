package com.parksmart.rest;

import com.parksmart.dto.ReservationDto;
import com.parksmart.dto.UserDto;
import com.parksmart.dto.UserRequest;
import com.parksmart.model.Role;
import com.parksmart.security.Secured;
import com.parksmart.service.ReservationService;
import com.parksmart.service.UserService;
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
import jakarta.ws.rs.core.SecurityContext;
import jakarta.ws.rs.core.UriInfo;

import java.util.List;

/** Gestion des utilisateurs (ADMIN) + historique d'un utilisateur (ADMIN ou l'utilisateur lui-même). */
@Path("users")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class UserResource {

    @Inject
    private UserService userService;
    @Inject
    private ReservationService reservationService;

    @GET
    @Secured(Role.ADMIN)
    public List<UserDto> list(@QueryParam("q") String q, @QueryParam("role") String role) {
        return userService.list(q, role);
    }

    @GET
    @Path("{id}")
    @Secured(Role.ADMIN)
    public UserDto get(@PathParam("id") Long id) {
        return userService.get(id);
    }

    /** Réservations d'un utilisateur : l'utilisateur lui-même ou un ADMIN (sinon 403). */
    @GET
    @Path("{id}/reservations")
    @Secured
    public List<ReservationDto> reservations(@Context SecurityContext sc, @PathParam("id") Long id,
                                             @QueryParam("status") String status) {
        return reservationService.listForUser(RestSupport.principal(sc), id, status);
    }

    @POST
    @Secured(Role.ADMIN)
    public Response create(UserRequest request, @Context UriInfo uri) {
        UserDto created = userService.create(request);
        return Response.created(uri.getAbsolutePathBuilder().path(String.valueOf(created.id())).build())
                .entity(created).build();
    }

    @PUT
    @Path("{id}")
    @Secured(Role.ADMIN)
    public UserDto update(@Context SecurityContext sc, @PathParam("id") Long id, UserRequest request) {
        return userService.update(id, request, RestSupport.principal(sc));
    }

    @DELETE
    @Path("{id}")
    @Secured(Role.ADMIN)
    public Response delete(@Context SecurityContext sc, @PathParam("id") Long id) {
        userService.delete(id, RestSupport.principal(sc));
        return Response.noContent().build();
    }
}
