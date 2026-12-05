package com.parksmart.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** Résultat d'une validation de réservation sans enregistrement (utilisé par SOAP validateReservation). */
public record ValidationReport(boolean valid, List<String> errors, String parkingName, String spotCode,
                               LocalDateTime endTime, BigDecimal estimatedPrice) {
}
