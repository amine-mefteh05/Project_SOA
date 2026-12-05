package com.parksmart.service;

import com.parksmart.dto.ParkingAvailabilityDto;
import com.parksmart.dto.ParkingDto;
import com.parksmart.dto.ParkingRequest;
import com.parksmart.dto.SpotDto;
import com.parksmart.dto.TariffDto;
import com.parksmart.dto.TariffRequest;
import com.parksmart.exception.BusinessValidationException;
import com.parksmart.exception.ConflictException;
import com.parksmart.exception.ResourceNotFoundException;
import com.parksmart.model.Parking;
import com.parksmart.model.ParkingSpot;
import com.parksmart.model.SpotStatus;
import com.parksmart.model.SpotType;
import com.parksmart.repository.ParkingRepository;
import com.parksmart.repository.ReservationRepository;
import com.parksmart.repository.TransactionManager;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Gestion des parkings, des tarifs et recherche des parkings disponibles. */
public class ParkingService {

    private final TransactionManager tm;
    private final ParkingRepository parkings;
    private final ReservationRepository reservations;
    private final PricingService pricing;

    public ParkingService(TransactionManager tm, ParkingRepository parkings, ReservationRepository reservations,
                          PricingService pricing) {
        this.tm = tm;
        this.parkings = parkings;
        this.reservations = reservations;
        this.pricing = pricing;
    }

    // ------------------------------------------------------------------ Lecture

    public List<ParkingDto> list(String city, String zone, String text, boolean activeOnly) {
        return tm.inTransaction(() -> {
            Set<Long> occupied = occupiedNow();
            return parkings.search(city, zone, text, activeOnly).stream()
                    .map(p -> DtoMapper.toDto(p, occupied)).toList();
        });
    }

    public ParkingDto get(Long id) {
        return tm.inTransaction(() -> DtoMapper.toDto(find(id), occupiedNow()));
    }

    public Map<String, List<String>> filters() {
        return tm.inTransaction(() -> {
            Map<String, List<String>> map = new LinkedHashMap<>();
            map.put("cities", parkings.findDistinctCities());
            map.put("zones", parkings.findDistinctZones());
            map.put("spotTypes", java.util.Arrays.stream(SpotType.values()).map(Enum::name).toList());
            return map;
        });
    }

    /**
     * Recherche des parkings ayant au moins une place libre sur [start, start + durée[.
     * Résultats triés par prix estimé croissant.
     */
    public List<ParkingAvailabilityDto> searchAvailable(String city, String zone, String text, LocalDateTime start,
                                                        int durationHours, String spotType, BigDecimal maxPrice) {
        SpotType type = EnumParser.parse(SpotType.class, spotType, "spotType");
        if (durationHours < PricingService.MIN_DURATION || durationHours > PricingService.MAX_DURATION) {
            throw new BusinessValidationException("La durée doit être comprise entre 1 et 72 heures.");
        }
        LocalDateTime from = start == null ? LocalDateTime.now() : start;
        LocalDateTime to = from.plusHours(durationHours);
        return tm.inTransaction(() -> {
            Set<Long> occupiedNow = occupiedNow();
            Set<Long> occupiedPeriod = reservations.findOccupiedSpotIds(null, from, to);
            List<ParkingAvailabilityDto> result = new ArrayList<>();
            for (Parking p : parkings.search(city, zone, text, true)) {
                Map<String, Integer> byType = new LinkedHashMap<>();
                int free = 0;
                for (ParkingSpot s : p.getSpots()) {
                    if (s.getStatus() != SpotStatus.EN_SERVICE || occupiedPeriod.contains(s.getId())) continue;
                    if (type != null && s.getType() != type) continue;
                    byType.merge(s.getType().name(), 1, Integer::sum);
                    free++;
                }
                if (free == 0) continue;
                BigDecimal price = pricing.calculate(p, type == null ? SpotType.STANDARD : type, durationHours)
                        .totalPrice();
                if (maxPrice != null && price.compareTo(maxPrice) > 0) continue;
                result.add(new ParkingAvailabilityDto(DtoMapper.toDto(p, occupiedNow), free, byType, from, to,
                        durationHours, price));
            }
            result.sort(Comparator.comparing(ParkingAvailabilityDto::estimatedPrice)
                    .thenComparing(a -> -a.freeSpots()));
            return result;
        });
    }

    /** Places d'un parking avec leur disponibilité sur la période demandée (maintenant + 1 h par défaut). */
    public List<SpotDto> spotsWithAvailability(Long parkingId, LocalDateTime start, Integer durationHours) {
        LocalDateTime from = start == null ? LocalDateTime.now() : start;
        LocalDateTime to = from.plusHours(durationHours == null || durationHours < 1 ? 1 : durationHours);
        return tm.inTransaction(() -> {
            Parking p = find(parkingId);
            Set<Long> occupied = reservations.findOccupiedSpotIds(parkingId, from, to);
            return p.getSpots().stream()
                    .map(s -> DtoMapper.toDto(s, s.getStatus() == SpotStatus.EN_SERVICE && !occupied.contains(s.getId())))
                    .toList();
        });
    }

    // ------------------------------------------------------------------ Écriture (ADMIN)

    public ParkingDto create(ParkingRequest req) {
        validate(req);
        return tm.inTransaction(() -> {
            if (parkings.findByCode(req.code().trim().toUpperCase()).isPresent()) {
                throw new ConflictException("PARKING_CODE_USED", "Le code parking " + req.code() + " existe déjà.");
            }
            Parking p = new Parking();
            apply(p, req);
            parkings.save(p);
            return DtoMapper.toDto(p, Set.of());
        });
    }

    public ParkingDto update(Long id, ParkingRequest req) {
        validate(req);
        return tm.inTransaction(() -> {
            Parking p = find(id);
            parkings.findByCode(req.code().trim().toUpperCase()).filter(o -> !o.getId().equals(id)).ifPresent(o -> {
                throw new ConflictException("PARKING_CODE_USED", "Le code parking " + req.code() + " existe déjà.");
            });
            apply(p, req);
            return DtoMapper.toDto(p, occupiedNow());
        });
    }

    /**
     * Suppression physique uniquement si aucune réservation n'a jamais été faite dans ce parking
     * (sinon l'historique serait perdu) : 409 et conseil de désactivation.
     */
    public void delete(Long id) {
        tm.run(() -> {
            Parking p = find(id);
            if (reservations.countByParking(id) > 0) {
                throw new ConflictException("PARKING_HAS_RESERVATIONS",
                        "Ce parking possède un historique de réservations : désactivez-le (active = false) au lieu de le supprimer.");
            }
            parkings.delete(p); // cascade : ses places sont supprimées aussi
        });
    }

    // ------------------------------------------------------------------ Tarifs

    public List<TariffDto> tariffs() {
        return tm.inTransaction(() -> parkings.findAll().stream().map(ParkingService::toTariff).toList());
    }

    public TariffDto tariff(Long parkingId) {
        return tm.inTransaction(() -> toTariff(find(parkingId)));
    }

    public TariffDto updateTariff(Long parkingId, TariffRequest req) {
        List<String> errors = new ArrayList<>();
        if (req == null) throw new BusinessValidationException("Corps de requête manquant.");
        validateRates(req.hourlyRate(), req.dailyRate(), errors);
        if (!errors.isEmpty()) throw new BusinessValidationException(errors);
        return tm.inTransaction(() -> {
            Parking p = find(parkingId);
            p.setHourlyRate(req.hourlyRate());
            p.setDailyRate(req.dailyRate());
            return toTariff(p);
        });
    }

    public PriceCalculation quote(Long parkingId, String spotType, int durationHours) {
        SpotType type = EnumParser.parse(SpotType.class, spotType, "spotType");
        return tm.inTransaction(() -> pricing.calculate(find(parkingId), type, durationHours));
    }

    // ------------------------------------------------------------------ Utilitaires

    Parking find(Long id) {
        return parkings.findById(id).orElseThrow(() -> new ResourceNotFoundException("Parking", id));
    }

    private Set<Long> occupiedNow() {
        LocalDateTime now = LocalDateTime.now();
        return reservations.findOccupiedSpotIds(null, now, now.plusMinutes(1));
    }

    private static TariffDto toTariff(Parking p) {
        Map<String, BigDecimal> multipliers = new LinkedHashMap<>();
        for (SpotType t : SpotType.values()) multipliers.put(t.name(), t.getMultiplier());
        return new TariffDto(p.getId(), p.getCode(), p.getName(), p.getCity(), p.getZone(), p.getHourlyRate(),
                p.getDailyRate(), multipliers);
    }

    private static void apply(Parking p, ParkingRequest r) {
        p.setCode(r.code().trim().toUpperCase());
        p.setName(r.name().trim());
        p.setAddress(r.address().trim());
        p.setCity(r.city().trim());
        p.setZone(r.zone().trim());
        p.setLatitude(r.latitude());
        p.setLongitude(r.longitude());
        p.setHourlyRate(r.hourlyRate());
        p.setDailyRate(r.dailyRate());
        p.setOpeningHours(r.openingHours());
        p.setCovered(Boolean.TRUE.equals(r.covered()));
        p.setEvCharging(Boolean.TRUE.equals(r.evCharging()));
        p.setDescription(r.description());
        p.setActive(r.active() == null || r.active());
    }

    private static void validate(ParkingRequest r) {
        if (r == null) throw new BusinessValidationException("Corps de requête manquant.");
        List<String> errors = new ArrayList<>();
        if (r.code() == null || !r.code().trim().toUpperCase().matches("PARK\\d{3}")) {
            errors.add("Le code doit respecter le format PARK000 (ex. PARK010).");
        }
        if (r.name() == null || r.name().isBlank()) errors.add("Le nom est obligatoire.");
        if (r.address() == null || r.address().isBlank()) errors.add("L'adresse est obligatoire.");
        if (r.city() == null || r.city().isBlank()) errors.add("La ville est obligatoire.");
        if (r.zone() == null || r.zone().isBlank()) errors.add("La zone est obligatoire.");
        if (r.latitude() != null && (r.latitude() < -90 || r.latitude() > 90)) errors.add("Latitude invalide.");
        if (r.longitude() != null && (r.longitude() < -180 || r.longitude() > 180)) errors.add("Longitude invalide.");
        validateRates(r.hourlyRate(), r.dailyRate(), errors);
        if (!errors.isEmpty()) throw new BusinessValidationException(errors);
    }

    private static void validateRates(BigDecimal hourly, BigDecimal daily, List<String> errors) {
        if (hourly == null || hourly.signum() <= 0) errors.add("Le tarif horaire doit être strictement positif.");
        if (daily == null || daily.signum() <= 0) errors.add("Le tarif journalier doit être strictement positif.");
        if (hourly != null && daily != null && hourly.signum() > 0 && daily.compareTo(hourly) < 0) {
            errors.add("Le tarif journalier doit être supérieur ou égal au tarif horaire.");
        }
    }
}
