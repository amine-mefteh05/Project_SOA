package com.parksmart.exception;

/** Utilisateur authentifié mais sans le rôle nécessaire : HTTP 403. */
public class AccessDeniedException extends ParkSmartException {
    public AccessDeniedException(String message) {
        super(403, "FORBIDDEN", message, null);
    }
}
