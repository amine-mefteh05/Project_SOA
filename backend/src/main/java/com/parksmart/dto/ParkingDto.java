package com.parksmart.dto;

import java.math.BigDecimal;

/**
 * Parking exposé par l'API avec ses indicateurs calculés en temps réel
 * (nombre de places, places libres maintenant, taux d'occupation).
 */
public record ParkingDto(Long id, String code, String name, String address, String city, String zone,
                         Double latitude, Double longitude, BigDecimal hourlyRate, BigDecimal dailyRate,
                         String openingHours, boolean covered, boolean evCharging, String description,
                         boolean active, int totalSpots, int spotsInService, int availableSpotsNow,
                         double occupancyRate) {
}
