package com.parksmart.exception;

import java.util.List;

/** Données invalides : HTTP 400. Contient la liste détaillée des erreurs de validation. */
public class BusinessValidationException extends ParkSmartException {
    public BusinessValidationException(List<String> errors) {
        super(400, "VALIDATION_ERROR", "Données invalides : " + String.join(" ; ", errors), errors);
    }

    public BusinessValidationException(String error) {
        this(List.of(error));
    }
}
