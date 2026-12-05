package com.parksmart.rest.error;

import com.parksmart.dto.ApiError;
import jakarta.persistence.OptimisticLockException;
import jakarta.persistence.PessimisticLockException;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

import java.time.LocalDateTime;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Filet de sécurité : toute exception imprévue devient une réponse 500 JSON
 * (la trace technique est journalisée côté serveur, jamais envoyée au client).
 * Les conflits de verrouillage concurrent sont traduits en 409.
 */
@Provider
public class ThrowableMapper implements ExceptionMapper<Throwable> {

    private static final Logger LOG = Logger.getLogger(ThrowableMapper.class.getName());

    @Context
    private UriInfo uriInfo;

    @Override
    public Response toResponse(Throwable e) {
        String path = uriInfo == null ? null : "/" + uriInfo.getPath();
        if (isLockConflict(e)) {
            return json(409, new ApiError(409, "CONCURRENT_MODIFICATION",
                    "Modification concurrente détectée : rechargez les données et réessayez.", List.of(), path,
                    LocalDateTime.now().withNano(0)));
        }
        LOG.log(Level.SEVERE, "Erreur interne sur " + path, e);
        return json(500, new ApiError(500, "INTERNAL_ERROR", "Erreur interne du serveur.", List.of(), path,
                LocalDateTime.now().withNano(0)));
    }

    private static boolean isLockConflict(Throwable e) {
        for (Throwable t = e; t != null; t = t.getCause()) {
            if (t instanceof OptimisticLockException || t instanceof PessimisticLockException
                    || t instanceof org.hibernate.StaleObjectStateException) return true;
        }
        return false;
    }

    private static Response json(int status, ApiError error) {
        return Response.status(status).type(MediaType.APPLICATION_JSON).entity(error).build();
    }
}
