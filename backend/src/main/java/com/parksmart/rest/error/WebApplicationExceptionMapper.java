package com.parksmart.rest.error;

import com.parksmart.dto.ApiError;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

import java.time.LocalDateTime;
import java.util.List;

/** Erreurs du framework (URL inconnue 404, méthode non autorisée 405, type non supporté 415...) au format JSON. */
@Provider
public class WebApplicationExceptionMapper implements ExceptionMapper<WebApplicationException> {

    @Context
    private UriInfo uriInfo;

    @Override
    public Response toResponse(WebApplicationException e) {
        int status = e.getResponse().getStatus();
        String code = switch (status) {
            case 400 -> "BAD_REQUEST";
            case 404 -> "NOT_FOUND";
            case 405 -> "METHOD_NOT_ALLOWED";
            case 406 -> "NOT_ACCEPTABLE";
            case 415 -> "UNSUPPORTED_MEDIA_TYPE";
            default -> "HTTP_" + status;
        };
        String message = status == 404 ? "Ressource introuvable." : e.getMessage();
        ApiError error = new ApiError(status, code, message, List.of(),
                uriInfo == null ? null : "/" + uriInfo.getPath(), LocalDateTime.now().withNano(0));
        return Response.status(status).type(MediaType.APPLICATION_JSON).entity(error).build();
    }
}
