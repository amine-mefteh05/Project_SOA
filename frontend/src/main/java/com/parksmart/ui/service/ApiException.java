package com.parksmart.ui.service;

import java.util.List;

/** Erreur renvoyée par un service web (REST ou SOAP Fault), prête à être affichée. */
public class ApiException extends RuntimeException {

    private final int status;
    private final String code;
    private final List<String> details;

    public ApiException(int status, String code, String message, List<String> details) {
        super(message);
        this.status = status;
        this.code = code;
        this.details = details == null ? List.of() : details;
    }

    public int getStatus() { return status; }
    public String getCode() { return code; }
    public List<String> getDetails() { return details; }

    /** Message lisible pour l'utilisateur (avec détails de validation éventuels). */
    public static String userMessage(Throwable t) {
        Throwable e = t;
        while (e != null && !(e instanceof ApiException) && e.getCause() != null && e.getCause() != e) e = e.getCause();
        if (e instanceof ApiException api) {
            if (api.getDetails().size() > 1) return "• " + String.join("\n• ", api.getDetails());
            return api.getMessage();
        }
        return t == null ? "Erreur inconnue" : (t.getMessage() == null ? t.getClass().getSimpleName() : t.getMessage());
    }
}
