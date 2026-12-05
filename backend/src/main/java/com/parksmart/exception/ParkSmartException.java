package com.parksmart.exception;

import java.util.List;

/**
 * Exception métier de base. Chaque sous-classe porte un code fonctionnel et le statut HTTP associé.
 * La couche REST la convertit en réponse JSON ({@code ApiErrorMapper}),
 * la couche SOAP la convertit en SOAP Fault ({@code ReservationFault}).
 */
public abstract class ParkSmartException extends RuntimeException {

    private final int httpStatus;
    private final String code;
    private final List<String> details;

    protected ParkSmartException(int httpStatus, String code, String message, List<String> details) {
        super(message);
        this.httpStatus = httpStatus;
        this.code = code;
        this.details = details == null ? List.of() : List.copyOf(details);
    }

    public int getHttpStatus() { return httpStatus; }
    public String getCode() { return code; }
    public List<String> getDetails() { return details; }
}
