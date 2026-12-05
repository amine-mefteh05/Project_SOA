package com.parksmart.rest;

import com.parksmart.ai.AssistantService;
import com.parksmart.dto.AssistantRequest;
import com.parksmart.dto.AssistantResponse;
import com.parksmart.exception.BusinessValidationException;
import com.parksmart.security.Secured;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

import java.util.Map;

/** Assistant intelligent (Gemini + mode de secours).
 * Gère la communication avec l'assistant IA basé sur Gemini. */
@Path("assistant")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class AssistantResource {

    @Inject
    private AssistantService assistantService;

    @GET
    @Path("status")
    public Map<String, Object> status() {
        return assistantService.status();
    }

    @POST
    @Path("ask")
    @Secured
    public AssistantResponse ask(AssistantRequest request) {
        if (request == null) throw new BusinessValidationException("Corps de requête manquant.");
        return assistantService.ask(request.message());
    }
}
