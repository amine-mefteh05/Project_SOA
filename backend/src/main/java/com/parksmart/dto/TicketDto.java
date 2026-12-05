package com.parksmart.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Ticket d'accès. {@code qrCodePngBase64} contient l'image PNG du QR Code encodée en Base64. */
public record TicketDto(String ticketNumber, Long reservationId, String reservationReference, String parkingName,
                        String parkingAddress, String spotCode, LocalDateTime startTime, LocalDateTime endTime,
                        String vehiclePlate, BigDecimal price, String reservationStatus, LocalDateTime issuedAt,
                        LocalDateTime validUntil, boolean valid, String qrContent, String qrCodePngBase64) {
}
