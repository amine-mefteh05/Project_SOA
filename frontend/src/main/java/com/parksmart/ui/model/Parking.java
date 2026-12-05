package com.parksmart.ui.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;

@JsonIgnoreProperties(ignoreUnknown = true)
public record Parking(Long id, String code, String name, String address, String city, String zone,
                      Double latitude, Double longitude, BigDecimal hourlyRate, BigDecimal dailyRate,
                      String openingHours, boolean covered, boolean evCharging, String description,
                      boolean active, int totalSpots, int spotsInService, int availableSpotsNow,
                      double occupancyRate) {
}
