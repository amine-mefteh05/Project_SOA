package com.parksmart.exception;

/**
 * Conflit avec l'état actuel des données : HTTP 409.
 * Exemples : chevauchement de réservations, e-mail déjà utilisé, suppression d'une ressource référencée.
 */
public class ConflictException extends ParkSmartException {
    public ConflictException(String code, String message) {
        super(409, code, message, null);
    }

    public static ConflictException reservationOverlap(String spotCode) {
        return new ConflictException("RESERVATION_CONFLICT",
                "La place " + spotCode + " est déjà réservée sur tout ou partie de cette période.");
    }
}
