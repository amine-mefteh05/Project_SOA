package com.parksmart.dto;

import java.math.BigDecimal;

public record PriceQuoteDto(Long parkingId, String parkingName, String spotType, int durationHours,
                            BigDecimal hourlyRate, BigDecimal dailyRate, BigDecimal multiplier,
                            BigDecimal basePrice, BigDecimal totalPrice, String currency, String explanation) {
}
