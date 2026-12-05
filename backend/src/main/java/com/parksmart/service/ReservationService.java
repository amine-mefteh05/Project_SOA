package com.parksmart.service;

import com.parksmart.dto.ReservationDto;
import com.parksmart.dto.ReservationRequest;
import com.parksmart.exception.AccessDeniedException;
import com.parksmart.exception.BusinessValidationException;
import com.parksmart.exception.ConflictException;
import com.parksmart.exception.ResourceNotFoundException;
import com.parksmart.model.ParkingSpot;
import com.parksmart.model.Reservation;
import com.parksmart.model.ReservationStatus;
import com.parksmart.model.SpotStatus;
import com.parksmart.model.User;
import com.parksmart.repository.ParkingSpotRepository;
import com.parksmart.repository.ReservationRepository;
import com.parksmart.repository.TransactionManager;
import com.parksmart.repository.UserRepository;
import com.parksmart.security.UserPrincipal;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * Cœur métier des réservations.
 * <ul>
 *   <li>Règle 3 : une réservation concerne une place et une période [début, fin[ ;</li>
 *   <li>Règle 4 : pas deux réservations CONFIRMÉES qui se chevauchent sur la même place
 *       (verrou pessimiste sur la place + vérification dans la même transaction) ;</li>
 *   <li>Règle 5 : l'annulation change le statut, la ligne reste dans l'historique ;</li>
 *   <li>Règle 6 : un ticket est généré à la confirmation ;</li>
 *   <li>Règle 7 : le prix est calculé par {@link PricingService}.</li>
 * </ul>
 */
public class ReservationService {

    private final TransactionManager tm;
    private final ReservationRepository reservations;
    private final ParkingSpotRepository spots;
    private final UserRepository users;
    private final PricingService pricing;
    private final TicketService tickets;
    private final ReservationValidator validator = new ReservationValidator();

    public ReservationService(TransactionManager tm, ReservationRepository reservations, ParkingSpotRepository spots,
                              UserRepository users, PricingService pricing, TicketService tickets) {
        this.tm = tm;
        this.reservations = reservations;
        this.spots = spots;
        this.users = users;
        this.pricing = pricing;
        this.tickets = tickets;
    }

    // ------------------------------------------------------------------ Création

    public ReservationDto create(UserPrincipal principal, ReservationRequest req) {
        if (req == null) throw new BusinessValidationException("Corps de requête manquant.");
        List<String> errors = validator.validate(req.spotId(), req.startTime(), req.durationHours(),
                req.vehiclePlate(), LocalDateTime.now());
        if (!errors.isEmpty()) throw new BusinessValidationException(errors);

        Long ownerId = principal.isAdmin() && req.userId() != null ? req.userId() : principal.id();

        return tm.inTransaction(() -> {
            User owner = users.findById(ownerId).orElseThrow(() -> new ResourceNotFoundException("Utilisateur", ownerId));
            if (!owner.isActive()) throw new BusinessValidationException("Le compte utilisateur est désactivé.");

            // Verrou pessimiste : les réservations concurrentes de cette place attendent ici.
            ParkingSpot spot = spots.findByIdForUpdate(req.spotId())
                    .orElseThrow(() -> new ResourceNotFoundException("Place", req.spotId()));
            checkSpotUsable(spot);

            LocalDateTime start = req.startTime().withSecond(0).withNano(0);
            LocalDateTime end = start.plusHours(req.durationHours());
            if (!reservations.findOverlapping(spot.getId(), start, end, null).isEmpty()) {
                throw ConflictException.reservationOverlap(spot.getCode());
            }

            Reservation r = new Reservation();
            r.setReference("TMP-" + UUID.randomUUID());
            r.setUser(owner);
            r.setSpot(spot);
            r.setStartTime(start);
            r.setEndTime(end);
            r.setDurationHours(req.durationHours());
            r.setPrice(pricing.calculate(spot.getParking(), spot.getType(), req.durationHours()).totalPrice());
            r.setStatus(ReservationStatus.CONFIRMEE);
            r.setVehiclePlate(normalizePlate(req.vehiclePlate()));
            reservations.save(r);
            reservations.flush(); // obtient l'identifiant auto-incrémenté
            r.setReference(String.format("RES%06d", r.getId()));

            r.setTicket(tickets.issue(r)); // règle 6 : ticket à la confirmation
            return DtoMapper.toDto(r);
        });
    }

    // ------------------------------------------------------------------ Validation sans enregistrement (SOAP)

    public ValidationReport validate(Long userId, Long spotId, LocalDateTime start, Integer durationHours, String plate) {
        List<String> errors = new ArrayList<>(validator.validate(spotId, start, durationHours, plate, LocalDateTime.now()));
        return tm.inTransaction(() -> {
            if (userId != null) {
                users.findById(userId).ifPresentOrElse(
                        u -> { if (!u.isActive()) errors.add("Le compte utilisateur " + userId + " est désactivé."); },
                        () -> errors.add("Utilisateur introuvable (id = " + userId + ")."));
            }
            ParkingSpot spot = spotId == null ? null : spots.findById(spotId).orElse(null);
            if (spotId != null && spot == null) errors.add("Place introuvable (id = " + spotId + ").");
            String parkingName = null, spotCode = null;
            LocalDateTime end = null;
            java.math.BigDecimal price = null;
            if (spot != null) {
                parkingName = spot.getParking().getName();
                spotCode = spot.getCode();
                if (spot.getStatus() != SpotStatus.EN_SERVICE) errors.add("La place " + spotCode + " est hors service.");
                if (!spot.getParking().isActive()) errors.add("Le parking " + parkingName + " est fermé (inactif).");
                if (start != null && durationHours != null && durationHours >= 1 && durationHours <= PricingService.MAX_DURATION) {
                    end = start.plusHours(durationHours);
                    if (!reservations.findOverlapping(spot.getId(), start, end, null).isEmpty()) {
                        errors.add("Conflit : la place " + spotCode + " est déjà réservée sur cette période.");
                    }
                    price = pricing.calculate(spot.getParking(), spot.getType(), durationHours).totalPrice();
                }
            }
            return new ValidationReport(errors.isEmpty(), List.copyOf(errors), parkingName, spotCode, end, price);
        });
    }

    // ------------------------------------------------------------------ Lecture

    public ReservationDto get(UserPrincipal principal, Long id) {
        return tm.inTransaction(() -> {
            Reservation r = findDetailed(id);
            checkOwnership(principal, r);
            return DtoMapper.toDto(r);
        });
    }

    public List<ReservationDto> search(Long userId, Long parkingId, String status) {
        ReservationStatus s = EnumParser.parse(ReservationStatus.class, status, "status");
        return tm.inTransaction(() -> reservations.search(userId, parkingId, s).stream().map(DtoMapper::toDto).toList());
    }

    public List<ReservationDto> listForUser(UserPrincipal principal, Long userId, String status) {
        if (!principal.isAdmin() && !principal.id().equals(userId)) {
            throw new AccessDeniedException("Vous ne pouvez consulter que vos propres réservations.");
        }
        return tm.inTransaction(() -> {
            users.findById(userId).orElseThrow(() -> new ResourceNotFoundException("Utilisateur", userId));
            return search(userId, null, status);
        });
    }

    // ------------------------------------------------------------------ Modification

    public ReservationDto update(UserPrincipal principal, Long id, ReservationRequest req) {
        if (req == null) throw new BusinessValidationException("Corps de requête manquant.");
        return tm.inTransaction(() -> {
            Reservation r = findDetailed(id);
            checkOwnership(principal, r);
            if (r.getStatus() != ReservationStatus.CONFIRMEE) {
                throw new ConflictException("RESERVATION_NOT_MODIFIABLE",
                        "Seule une réservation confirmée peut être modifiée (statut actuel : " + r.getStatus() + ").");
            }
            if (!r.getStartTime().isAfter(LocalDateTime.now())) {
                throw new ConflictException("RESERVATION_STARTED", "Une réservation déjà commencée ne peut plus être modifiée.");
            }
            Long spotId = req.spotId() == null ? r.getSpot().getId() : req.spotId();
            LocalDateTime start = req.startTime() == null ? r.getStartTime() : req.startTime().withSecond(0).withNano(0);
            int duration = req.durationHours() == null ? r.getDurationHours() : req.durationHours();
            String plate = req.vehiclePlate() == null ? r.getVehiclePlate() : req.vehiclePlate();

            List<String> errors = validator.validate(spotId, start, duration, plate, LocalDateTime.now());
            if (!errors.isEmpty()) throw new BusinessValidationException(errors);

            ParkingSpot spot = spots.findByIdForUpdate(spotId).orElseThrow(() -> new ResourceNotFoundException("Place", spotId));
            checkSpotUsable(spot);
            LocalDateTime end = start.plusHours(duration);
            if (!reservations.findOverlapping(spotId, start, end, r.getId()).isEmpty()) {
                throw ConflictException.reservationOverlap(spot.getCode());
            }
            r.setSpot(spot);
            r.setStartTime(start);
            r.setEndTime(end);
            r.setDurationHours(duration);
            r.setVehiclePlate(normalizePlate(plate));
            r.setPrice(pricing.calculate(spot.getParking(), spot.getType(), duration).totalPrice());
            if (r.getTicket() != null) r.getTicket().setValidUntil(end);
            return DtoMapper.toDto(r);
        });
    }

    // ------------------------------------------------------------------ Annulation (règle 5)

    public ReservationDto cancel(UserPrincipal principal, Long id) {
        return tm.inTransaction(() -> {
            Reservation r = findDetailed(id);
            checkOwnership(principal, r);
            if (r.getStatus() != ReservationStatus.CONFIRMEE) {
                throw new ConflictException("RESERVATION_NOT_CANCELLABLE",
                        "Cette réservation ne peut pas être annulée (statut actuel : " + r.getStatus() + ").");
            }
            if (!r.getEndTime().isAfter(LocalDateTime.now())) {
                throw new ConflictException("RESERVATION_FINISHED", "Cette réservation est déjà terminée.");
            }
            r.setStatus(ReservationStatus.ANNULEE);
            r.setCancelledAt(LocalDateTime.now());
            return DtoMapper.toDto(r);
        });
    }

    /** Appelé périodiquement : CONFIRMEE → TERMINEE lorsque la période est écoulée. */
    public int completeExpiredReservations() {
        return tm.inTransaction(() -> reservations.markCompleted(LocalDateTime.now()));
    }

    // ------------------------------------------------------------------ Utilitaires

    private Reservation findDetailed(Long id) {
        return reservations.findDetailedById(id).orElseThrow(() -> new ResourceNotFoundException("Réservation", id));
    }

    private static void checkOwnership(UserPrincipal principal, Reservation r) {
        if (!principal.isAdmin() && !r.getUser().getId().equals(principal.id())) {
            throw new AccessDeniedException("Cette réservation appartient à un autre utilisateur.");
        }
    }

    private static void checkSpotUsable(ParkingSpot spot) {
        if (spot.getStatus() != SpotStatus.EN_SERVICE) {
            throw new BusinessValidationException("La place " + spot.getCode() + " est hors service.");
        }
        if (!spot.getParking().isActive()) {
            throw new BusinessValidationException("Le parking " + spot.getParking().getName() + " est fermé.");
        }
    }

    private static String normalizePlate(String plate) {
        return plate == null || plate.isBlank() ? null : plate.trim().toUpperCase(Locale.ROOT).replaceAll("\\s+", " ");
    }
}
