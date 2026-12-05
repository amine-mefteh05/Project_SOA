package com.parksmart.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;

/** Résultat de recherche : un parking avec ses places libres sur la période demandée et le prix estimé. */
public record ParkingAvailabilityDto(ParkingDto parking, int freeSpots, Map<String, Integer> freeSpotsByType,
                                     LocalDateTime start, LocalDateTime end, int durationHours,
                                     BigDecimal estimatedPrice) {
}
