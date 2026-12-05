package com.parksmart.ui.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;
import java.util.Map;

@JsonIgnoreProperties(ignoreUnknown = true)
public record Tariff(Long parkingId, String parkingCode, String parkingName, String city, String zone,
                     BigDecimal hourlyRate, BigDecimal dailyRate, Map<String, BigDecimal> spotTypeMultipliers) {
}
