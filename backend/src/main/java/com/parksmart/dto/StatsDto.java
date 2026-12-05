package com.parksmart.dto;

import java.math.BigDecimal;
import java.util.List;

/** Statistiques globales du tableau de bord administrateur (calculées à partir de MySQL). */
public record StatsDto(long totalParkings, long activeParkings, long totalSpots, long spotsInService,
                       long outOfServiceSpots, long availableSpotsNow, long occupiedSpotsNow,
                       long confirmedReservations, long cancelledReservations, long completedReservations,
                       long totalReservations, BigDecimal estimatedRevenue, double occupancyRate,
                       long totalDrivers, List<ParkingStatsDto> perParking, List<DailyStatsDto> lastDays) {

    public record ParkingStatsDto(Long parkingId, String code, String name, long totalSpots, long occupiedNow,
                                  double occupancyRate, long reservations, BigDecimal revenue) {
    }

    public record DailyStatsDto(String date, long reservations, BigDecimal revenue) {
    }
}
