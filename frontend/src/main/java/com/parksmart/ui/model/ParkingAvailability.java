package com.parksmart.ui.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ParkingAvailability(Parking parking, int freeSpots, Map<String, Integer> freeSpotsByType,
                                  LocalDateTime start, LocalDateTime end, int durationHours,
                                  BigDecimal estimatedPrice) {
}
