package com.parksmart.ui.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record Stats(long totalParkings, long activeParkings, long totalSpots, long spotsInService,
                    long outOfServiceSpots, long availableSpotsNow, long occupiedSpotsNow,
                    long confirmedReservations, long cancelledReservations, long completedReservations,
                    long totalReservations, BigDecimal estimatedRevenue, double occupancyRate, long totalDrivers,
                    List<ParkingStats> perParking, List<DailyStats> lastDays) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ParkingStats(Long parkingId, String code, String name, long totalSpots, long occupiedNow,
                               double occupancyRate, long reservations, BigDecimal revenue) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record DailyStats(String date, long reservations, BigDecimal revenue) {
    }
}
