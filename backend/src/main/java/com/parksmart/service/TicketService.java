package com.parksmart.service;

import com.parksmart.dto.TicketDto;
import com.parksmart.exception.AccessDeniedException;
import com.parksmart.exception.ConflictException;
import com.parksmart.exception.ResourceNotFoundException;
import com.parksmart.model.Reservation;
import com.parksmart.model.ReservationStatus;
import com.parksmart.model.Ticket;
import com.parksmart.repository.ReservationRepository;
import com.parksmart.repository.TicketRepository;
import com.parksmart.repository.TransactionManager;
import com.parksmart.security.UserPrincipal;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.HexFormat;

/** Génération et consultation des tickets (règle 6) avec QR Code. */
public class TicketService {

    private static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private final SecureRandom random = new SecureRandom();
    private final TransactionManager tm;
    private final TicketRepository tickets;
    private final ReservationRepository reservations;
    private final QrCodeService qrCodes;

    public TicketService(TransactionManager tm, TicketRepository tickets, ReservationRepository reservations,
                         QrCodeService qrCodes) {
        this.tm = tm;
        this.tickets = tickets;
        this.reservations = reservations;
        this.qrCodes = qrCodes;
    }

    /** Crée le ticket d'une réservation confirmée (doit être appelé dans une transaction). */
    public Ticket issue(Reservation r) {
        if (r.getStatus() != ReservationStatus.CONFIRMEE) {
            throw new ConflictException("RESERVATION_NOT_CONFIRMED",
                    "Un ticket ne peut être généré que pour une réservation confirmée (statut : " + r.getStatus() + ").");
        }
        Ticket t = new Ticket();
        t.setReservation(r);
        t.setTicketNumber("TCK-" + r.getStartTime().format(DateTimeFormatter.BASIC_ISO_DATE) + "-" + randomCode(6));
        byte[] token = new byte[16];
        random.nextBytes(token);
        t.setQrToken(HexFormat.of().formatHex(token));
        t.setIssuedAt(LocalDateTime.now());
        t.setValidUntil(r.getEndTime());
        tickets.save(t);
        r.setTicket(t);
        return t;
    }

    /**
     * Retourne le ticket d'une réservation ; le crée s'il n'existe pas encore (idempotent).
     * Utilisé par l'opération SOAP generateTicket.
     */
    public TicketDto generateForReservation(Long reservationId) {
        return tm.inTransaction(() -> {
            Reservation r = reservations.findDetailedById(reservationId)
                    .orElseThrow(() -> new ResourceNotFoundException("Réservation", reservationId));
            if (r.getStatus() == ReservationStatus.ANNULEE) {
                throw new ConflictException("RESERVATION_NOT_CONFIRMED", "La réservation " + r.getReference()
                        + " est annulée : aucun ticket ne peut être délivré.");
            }
            Ticket t = r.getTicket();
            if (t == null) {
                t = issue(r);
            }
            return toDto(t, true);
        });
    }

    public TicketDto getByReservation(UserPrincipal principal, Long reservationId) {
        return tm.inTransaction(() -> {
            Ticket t = tickets.findByReservationId(reservationId)
                    .orElseThrow(() -> new ResourceNotFoundException("Ticket de la réservation", reservationId));
            checkOwnership(principal, t.getReservation());
            return toDto(t, true);
        });
    }

    public byte[] qrCodePng(UserPrincipal principal, String ticketNumber, int size) {
        return tm.inTransaction(() -> {
            Ticket t = tickets.findByTicketNumber(ticketNumber)
                    .orElseThrow(() -> new ResourceNotFoundException("Ticket", ticketNumber));
            checkOwnership(principal, t.getReservation());
            return qrCodes.generatePng(t.qrContent(), size);
        });
    }

    /** Contrôle d'un ticket scanné à l'entrée du parking (contenu du QR Code ou jeton seul). */
    public TicketDto verify(String scanned) {
        String token = scanned == null ? "" : scanned.trim();
        if (token.startsWith("PARKSMART|")) {
            String[] parts = token.split("\\|");
            token = parts.length == 3 ? parts[2] : "";
        }
        String finalToken = token;
        return tm.inTransaction(() -> toDto(tickets.findByQrToken(finalToken)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket", "QR inconnu")), false));
    }

    TicketDto toDto(Ticket t, boolean withImage) {
        Reservation r = t.getReservation();
        boolean valid = r.getStatus() == ReservationStatus.CONFIRMEE && LocalDateTime.now().isBefore(t.getValidUntil());
        String image = withImage ? Base64.getEncoder().encodeToString(
                qrCodes.generatePng(t.qrContent(), QrCodeService.DEFAULT_SIZE)) : null;
        return new TicketDto(t.getTicketNumber(), r.getId(), r.getReference(), r.getSpot().getParking().getName(),
                r.getSpot().getParking().getAddress(), r.getSpot().getCode(), r.getStartTime(), r.getEndTime(),
                r.getVehiclePlate(), r.getPrice(), r.getStatus().name(), t.getIssuedAt(), t.getValidUntil(), valid,
                t.qrContent(), image);
    }

    private static void checkOwnership(UserPrincipal principal, Reservation r) {
        if (principal != null && !principal.isAdmin() && !r.getUser().getId().equals(principal.id())) {
            throw new AccessDeniedException("Ce ticket appartient à un autre utilisateur.");
        }
    }

    private String randomCode(int length) {
        StringBuilder sb = new StringBuilder(length);
        for (int i = 0; i < length; i++) sb.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
        return sb.toString();
    }
}
