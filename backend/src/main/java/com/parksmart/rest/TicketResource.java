package com.parksmart.rest;

import com.parksmart.dto.TicketDto;
import com.parksmart.model.Role;
import com.parksmart.security.Secured;
import com.parksmart.service.TicketService;
import jakarta.inject.Inject;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.SecurityContext;

/** Tickets : image du QR Code et contrôle d'un QR scanné. */
@Path("tickets")
@Secured
public class TicketResource {

    @Inject
    private TicketService ticketService;

    /** Image PNG du QR Code (taille 120 à 800 px). */
    @GET
    @Path("{ticketNumber}/qrcode")
    @Produces("image/png")
    public byte[] qrCode(@Context SecurityContext sc, @PathParam("ticketNumber") String number,
                         @QueryParam("size") @DefaultValue("280") int size) {
        return ticketService.qrCodePng(RestSupport.principal(sc), number, Math.max(120, Math.min(800, size)));
    }

    /** Contrôle d'accès (agent / administrateur) : GET /api/tickets/verify?code=PARKSMART|TCK-...|jeton */
    @GET
    @Path("verify")
    @Secured(Role.ADMIN)
    @Produces(MediaType.APPLICATION_JSON)
    public TicketDto verify(@QueryParam("code") String code) {
        return ticketService.verify(code);
    }
}
