package com.parksmart.rest;

import com.parksmart.config.AppConfig;
import com.parksmart.config.ApplicationContext;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/** GET /api/health : état du serveur (utilisé par l'interface JavaFX pour afficher la connexion).
 * Permet de vérifier si les composants principaux fonctionnent. */
@Path("health")
@Produces(MediaType.APPLICATION_JSON)
public class HealthResource {

    @Inject
    private ApplicationContext ctx;

    @GET
    public Map<String, Object> health() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("status", "UP");
        m.put("time", LocalDateTime.now().withNano(0));
        m.put("database", ctx.tm.inTransaction(() -> ctx.parkingRepository.count() >= 0) ? "UP" : "DOWN");
        m.put("soapWsdl", AppConfig.soapAddress() + "?wsdl");
        m.put("assistant", ctx.assistantService.status().get("mode"));
        return m;
    }
}
