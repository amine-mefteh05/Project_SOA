package com.parksmart.exception;

import java.text.Normalizer;
import java.util.Locale;

/** Ressource introuvable : HTTP 404. Le code est dérivé du nom (ex. « Réservation » → RESERVATION_NOT_FOUND). */
public class ResourceNotFoundException extends ParkSmartException {
    public ResourceNotFoundException(String resource, Object id) {
        super(404, toCode(resource) + "_NOT_FOUND", resource + " introuvable (id = " + id + ")", null);
    }

    private static String toCode(String resource) {
        String ascii = Normalizer.normalize(resource, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return ascii.toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9]+", "_").replaceAll("^_|_$", "");
    }
}
