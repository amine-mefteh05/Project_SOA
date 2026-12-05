package com.parksmart.exception;

/** Utilisateur non authentifié ou identifiants incorrects : HTTP 401. */
public class AuthenticationException extends ParkSmartException {
    public AuthenticationException(String message) {
        super(401, "UNAUTHORIZED", message, null);
    }
}
