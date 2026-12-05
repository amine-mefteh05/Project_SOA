package com.parksmart.rest.error;

import com.parksmart.dto.ApiError;
import com.parksmart.exception.ParkSmartException;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

import java.time.LocalDateTime;

/** Exceptions métier → statut HTTP adapté (400, 401, 403, 404, 409) + corps JSON {@link ApiError}. */
@Provider
public class ParkSmartExceptionMapper implements ExceptionMapper<ParkSmartException> {

    @Context
    private UriInfo uriInfo;

    @Override
    public Response toResponse(ParkSmartException e) {
        ApiError error = new ApiError(e.getHttpStatus(), e.getCode(), e.getMessage(), e.getDetails(),
                uriInfo == null ? null : "/" + uriInfo.getPath(), LocalDateTime.now().withNano(0));
        return Response.status(e.getHttpStatus()).type(MediaType.APPLICATION_JSON).entity(error).build();
    }
}
