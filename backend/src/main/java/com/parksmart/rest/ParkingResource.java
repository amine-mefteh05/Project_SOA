package com.parksmart.rest;

import com.parksmart.dto.ParkingAvailabilityDto;
import com.parksmart.dto.ParkingDto;
import com.parksmart.dto.ParkingRequest;
import com.parksmart.dto.SpotDto;
import com.parksmart.model.Role;
import com.parksmart.security.Secured;
import com.parksmart.service.ParkingService;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.DefaultValue;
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
import java.util.Map;

/**
 * Ressource REST des parkings.
 * Lecture publique (catalogue), création / modification / suppression réservées à l'ADMIN.
 */
@Path("parkings")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class ParkingResource {

    @Inject
    private ParkingService parkingService;

    /** GET /api/parkings?city=Sfax&zone=Centre-ville&q=gare&all=true */
    @GET
    public List<ParkingDto> list(@QueryParam("city") String city, @QueryParam("zone") String zone,
                                 @QueryParam("q") String q, @QueryParam("all") @DefaultValue("false") boolean all) {
        return parkingService.list(city, zone, q, !all);
    }

    /** Valeurs possibles pour les filtres de recherche (villes, zones, types de place). */
    @GET
    @Path("filters")
    public Map<String, List<String>> filters() {
        return parkingService.filters();
    }

    /** GET /api/parkings/search?zone=Centre-ville&start=2026-12-05T10:00&duration=3&spotType=STANDARD&maxPrice=10 */
    @GET
    @Path("search")
    public List<ParkingAvailabilityDto> search(@QueryParam("city") String city, @QueryParam("zone") String zone,
                                               @QueryParam("q") String q, @QueryParam("start") String start,
                                               @QueryParam("duration") @DefaultValue("1") int duration,
                                               @QueryParam("spotType") String spotType,
                                               @QueryParam("maxPrice") String maxPrice) {
        return parkingService.searchAvailable(city, zone, q, RestSupport.dateTime(start, "start"), duration, spotType,
                RestSupport.decimal(maxPrice, "maxPrice"));
    }

    @GET
    @Path("{id}")
    public ParkingDto get(@PathParam("id") Long id) {
        return parkingService.get(id);
    }

    /** Places du parking avec disponibilité sur la période [start, start + duration[. */
    @GET
    @Path("{id}/spots")
    public List<SpotDto> spots(@PathParam("id") Long id, @QueryParam("start") String start,
                               @QueryParam("duration") @DefaultValue("1") int duration) {
        return parkingService.spotsWithAvailability(id, RestSupport.dateTime(start, "start"), duration);
    }

    @POST
    @Secured(Role.ADMIN)
    public Response create(ParkingRequest request, @Context UriInfo uri) {
        ParkingDto created = parkingService.create(request);
        return Response.created(uri.getAbsolutePathBuilder().path(String.valueOf(created.id())).build())
                .entity(created).build();
    }

    @PUT
    @Path("{id}")
    @Secured(Role.ADMIN)
    public ParkingDto update(@PathParam("id") Long id, ParkingRequest request) {
        return parkingService.update(id, request);
    }

    @DELETE
    @Path("{id}")
    @Secured(Role.ADMIN)
    public Response delete(@PathParam("id") Long id) {
        parkingService.delete(id);
        return Response.noContent().build();
    }
}
