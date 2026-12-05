package com.parksmart.ui.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@JsonIgnoreProperties(ignoreUnknown = true)
public record Reservation(Long id, String reference, Long userId, String userName, String userEmail,
                          Long parkingId, String parkingName, String parkingAddress, Long spotId,
                          String spotCode, String spotType, LocalDateTime startTime, LocalDateTime endTime,
                          int durationHours, BigDecimal price, String status, String vehiclePlate,
                          LocalDateTime createdAt, LocalDateTime cancelledAt, String ticketNumber) {
    public boolean isCancellable() {
        return "CONFIRMEE".equals(status) && endTime != null && endTime.isAfter(LocalDateTime.now());
    }
}
