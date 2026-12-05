package com.parksmart.ui.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Ticket (reçu par SOAP generateTicket ou par REST). {@code qrCodePngBase64} = image du QR Code. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record Ticket(String ticketNumber, Long reservationId, String reservationReference, String parkingName,
                     String parkingAddress, String spotCode, LocalDateTime startTime, LocalDateTime endTime,
                     String vehiclePlate, BigDecimal price, String reservationStatus, LocalDateTime issuedAt,
                     LocalDateTime validUntil, boolean valid, String qrContent, String qrCodePngBase64) {
}
