package com.parksmart.rest.error;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.parksmart.dto.ApiError;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

import java.time.LocalDateTime;
import java.util.List;

/** JSON mal formé ou valeur de type incorrect (ex. date invalide) → 400. */
@Provider
public class JsonProcessingExceptionMapper implements ExceptionMapper<JsonProcessingException> {

    @Context
    private UriInfo uriInfo;

    @Override
    public Response toResponse(JsonProcessingException e) {
        ApiError error = new ApiError(400, "INVALID_JSON", "Corps JSON invalide : " + e.getOriginalMessage(),
                List.of(), uriInfo == null ? null : "/" + uriInfo.getPath(), LocalDateTime.now().withNano(0));
        return Response.status(400).type(MediaType.APPLICATION_JSON).entity(error).build();
    }
}
