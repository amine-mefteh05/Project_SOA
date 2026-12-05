package com.parksmart.rest;

import com.parksmart.dto.StatsDto;
import com.parksmart.model.Role;
import com.parksmart.security.Secured;
import com.parksmart.service.StatisticsService;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

/** Statistiques du tableau de bord administrateur. */
@Path("stats")
@Secured(Role.ADMIN)
@Produces(MediaType.APPLICATION_JSON)
public class StatsResource {

    @Inject
    private StatisticsService statisticsService;

    @GET
    public StatsDto stats() {
        return statisticsService.compute();
    }
}
