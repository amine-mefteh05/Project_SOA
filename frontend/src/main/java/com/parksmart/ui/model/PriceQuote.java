package com.parksmart.ui.model;

import java.math.BigDecimal;

/** Devis obtenu via l'opération SOAP calculatePrice. */
public record PriceQuote(String parkingName, String spotType, int durationHours, BigDecimal hourlyRate,
                         BigDecimal dailyRate, BigDecimal multiplier, BigDecimal basePrice, BigDecimal totalPrice,
                         String explanation) {
}
