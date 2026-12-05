package com.parksmart.rest;

import com.parksmart.config.ApplicationContext;
import com.parksmart.rest.error.JsonProcessingExceptionMapper;
import com.parksmart.rest.error.ParkSmartExceptionMapper;
import com.parksmart.rest.error.ThrowableMapper;
import com.parksmart.rest.error.WebApplicationExceptionMapper;
import com.parksmart.security.AuthenticationFilter;
import org.glassfish.jersey.internal.inject.AbstractBinder;
import org.glassfish.jersey.jackson.JacksonFeature;
import org.glassfish.jersey.server.ResourceConfig;

/**
 * Configuration Jersey : ressources REST, filtre de sécurité, gestion centralisée des erreurs,
 * sérialisation JSON (Jackson) et injection des services de la couche métier.
 */
public class RestApplication extends ResourceConfig {

    public RestApplication(ApplicationContext ctx) {
        // Ressources REST
        register(HealthResource.class);
        register(AuthResource.class);
        register(ParkingResource.class);
        register(SpotResource.class);
        register(ReservationResource.class);
        register(TicketResource.class);
        register(UserResource.class);
        register(TariffResource.class);
        register(StatsResource.class);
        register(AssistantResource.class);
        register(XmlResource.class);

        // JSON (Jackson) sans les mappers d'erreurs par défaut : nos mappers produisent un format unique
        register(JacksonFeature.withoutExceptionMappers());
        register(JacksonConfig.class);

        // Sécurité + CORS + erreurs
        register(AuthenticationFilter.class);
        register(CorsFilter.class);
        register(ParkSmartExceptionMapper.class);
        register(WebApplicationExceptionMapper.class);
        register(JsonProcessingExceptionMapper.class);
        register(ThrowableMapper.class);

        // Injection (HK2) des services partagés avec la couche SOAP
        register(new AbstractBinder() {
            @Override
            protected void configure() {
                bind(ctx).to(ApplicationContext.class);
                bind(ctx.tokenService).to(com.parksmart.security.TokenService.class);
                bind(ctx.authService).to(com.parksmart.service.AuthService.class);
                bind(ctx.userService).to(com.parksmart.service.UserService.class);
                bind(ctx.parkingService).to(com.parksmart.service.ParkingService.class);
                bind(ctx.spotService).to(com.parksmart.service.SpotService.class);
                bind(ctx.reservationService).to(com.parksmart.service.ReservationService.class);
                bind(ctx.ticketService).to(com.parksmart.service.TicketService.class);
                bind(ctx.statisticsService).to(com.parksmart.service.StatisticsService.class);
                bind(ctx.assistantService).to(com.parksmart.ai.AssistantService.class);
            }
        });
    }
}
