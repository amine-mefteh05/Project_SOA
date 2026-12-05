package com.parksmart.ui.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** Résultat de l'opération SOAP validateReservation. */
public record ValidationOutcome(boolean valid, List<String> errors, LocalDateTime endTime, BigDecimal estimatedPrice) {
}
