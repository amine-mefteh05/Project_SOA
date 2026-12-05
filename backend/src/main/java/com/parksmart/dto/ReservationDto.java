package com.parksmart.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ReservationDto(Long id, String reference, Long userId, String userName, String userEmail,
                             Long parkingId, String parkingName, String parkingAddress, Long spotId,
                             String spotCode, String spotType, LocalDateTime startTime, LocalDateTime endTime,
                             int durationHours, BigDecimal price, String status, String vehiclePlate,
                             LocalDateTime createdAt, LocalDateTime cancelledAt, String ticketNumber) {
}
