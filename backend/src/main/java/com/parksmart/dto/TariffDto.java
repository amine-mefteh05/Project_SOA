package com.parksmart.dto;

import java.math.BigDecimal;
import java.util.Map;

/** Grille tarifaire d'un parking + coefficients par type de place. */
public record TariffDto(Long parkingId, String parkingCode, String parkingName, String city, String zone,
                        BigDecimal hourlyRate, BigDecimal dailyRate, Map<String, BigDecimal> spotTypeMultipliers) {
}
