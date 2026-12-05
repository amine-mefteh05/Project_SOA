package com.parksmart.dto;

import java.time.LocalDateTime;

/**
 * Demande de réservation. {@code userId} n'est pris en compte que pour un administrateur
 * (réservation pour le compte d'un conducteur) ; un conducteur réserve toujours pour lui-même.
 */
public record ReservationRequest(Long spotId, LocalDateTime startTime, Integer durationHours, String vehiclePlate,
                                 Long userId) {
}
