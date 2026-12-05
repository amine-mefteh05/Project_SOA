package com.parksmart.service;

import java.math.BigDecimal;

/** Détail d'un calcul de prix (utilisé par REST, SOAP et l'assistant IA). */
public record PriceCalculation(int durationHours, BigDecimal hourlyRate, BigDecimal dailyRate, BigDecimal multiplier,
                               int fullDays, int remainingHours, BigDecimal basePrice, BigDecimal totalPrice,
                               String currency, String explanation) {
}
