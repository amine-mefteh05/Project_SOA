package com.parksmart.rest;

import com.parksmart.exception.AuthenticationException;
import com.parksmart.exception.BusinessValidationException;
import com.parksmart.security.UserPrincipal;
import jakarta.ws.rs.core.SecurityContext;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;

/** Méthodes utilitaires communes aux ressources REST. */
final class RestSupport {

    private RestSupport() {
    }

    static UserPrincipal principal(SecurityContext sc) {
        if (sc == null || !(sc.getUserPrincipal() instanceof UserPrincipal p)) {
            throw new AuthenticationException("Authentification requise.");
        }
        return p;
    }

    /** Paramètre de date ISO (2026-12-05T10:00 ou 2026-12-05T10:00:00) ; null si absent ; 400 si mal formé. */
    static LocalDateTime dateTime(String value, String name) {
        if (value == null || value.isBlank()) return null;
        try {
            return LocalDateTime.parse(value.trim());
        } catch (DateTimeParseException e) {
            throw new BusinessValidationException("Paramètre " + name + " invalide : format attendu yyyy-MM-ddTHH:mm[:ss].");
        }
    }

    static BigDecimal decimal(String value, String name) {
        if (value == null || value.isBlank()) return null;
        try {
            return new BigDecimal(value.trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            throw new BusinessValidationException("Paramètre " + name + " invalide : nombre attendu.");
        }
    }
}
