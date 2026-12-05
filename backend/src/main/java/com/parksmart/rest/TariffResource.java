package com.parksmart.rest;

import com.parksmart.dto.PriceQuoteDto;
import com.parksmart.dto.TariffDto;
import com.parksmart.dto.TariffRequest;
import com.parksmart.model.Role;
import com.parksmart.security.Secured;
import com.parksmart.service.ParkingService;
import com.parksmart.service.PriceCalculation;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;

import java.util.List;

/** Gestion des tarifs (/api/tariffs) : lecture publique, modification ADMIN. */
@Path("tariffs")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class TariffResource {

    @Inject
    private ParkingService parkingService;

    @GET
    public List<TariffDto> list() {
        return parkingService.tariffs();
    }

    @GET
    @Path("{parkingId}")
    public TariffDto get(@PathParam("parkingId") Long parkingId) {
        return parkingService.tariff(parkingId);
    }

    @PUT
    @Path("{parkingId}")
    @Secured(Role.ADMIN)
    public TariffDto update(@PathParam("parkingId") Long parkingId, TariffRequest request) {
        return parkingService.updateTariff(parkingId, request);
    }

    /** Devis (même calcul que l'opération SOAP calculatePrice). */
    @GET
    @Path("quote")
    public PriceQuoteDto quote(@QueryParam("parkingId") Long parkingId,
                               @QueryParam("duration") @DefaultValue("1") int duration,
                               @QueryParam("spotType") String spotType) {
        if (parkingId == null) {
            throw new com.parksmart.exception.BusinessValidationException("Le paramètre parkingId est obligatoire.");
        }
        PriceCalculation c = parkingService.quote(parkingId, spotType, duration);
        return new PriceQuoteDto(parkingId, parkingService.get(parkingId).name(),
                spotType == null ? "STANDARD" : spotType.toUpperCase(), c.durationHours(), c.hourlyRate(),
                c.dailyRate(), c.multiplier(), c.basePrice(), c.totalPrice(), c.currency(), c.explanation());
    }
}
