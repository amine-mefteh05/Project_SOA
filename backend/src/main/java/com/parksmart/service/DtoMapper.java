package com.parksmart.service;

import com.parksmart.dto.ParkingDto;
import com.parksmart.dto.ReservationDto;
import com.parksmart.dto.SpotDto;
import com.parksmart.dto.UserDto;
import com.parksmart.model.Parking;
import com.parksmart.model.ParkingSpot;
import com.parksmart.model.Reservation;
import com.parksmart.model.SpotStatus;
import com.parksmart.model.User;

import java.util.Set;

/** Conversion entités JPA → DTO JSON (appelée à l'intérieur d'une transaction). */
public final class DtoMapper {

    private DtoMapper() {
    }

    public static UserDto toDto(User u, long reservationCount) {
        return new UserDto(u.getId(), u.getFullName(), u.getEmail(), u.getPhone(), u.getRole().name(),
                u.isActive(), u.getCreatedAt(), reservationCount);
    }

    /**
     * @param occupiedNow identifiants des places occupées en ce moment (réservations confirmées en cours)
     */
    public static ParkingDto toDto(Parking p, Set<Long> occupiedNow) {
        int total = p.getSpots().size();
        int inService = (int) p.getSpots().stream().filter(s -> s.getStatus() == SpotStatus.EN_SERVICE).count();
        int occupied = (int) p.getSpots().stream()
                .filter(s -> s.getStatus() == SpotStatus.EN_SERVICE && occupiedNow.contains(s.getId())).count();
        double rate = inService == 0 ? 0 : Math.round(occupied * 1000.0 / inService) / 10.0;
        return new ParkingDto(p.getId(), p.getCode(), p.getName(), p.getAddress(), p.getCity(), p.getZone(),
                p.getLatitude(), p.getLongitude(), p.getHourlyRate(), p.getDailyRate(), p.getOpeningHours(),
                p.isCovered(), p.isEvCharging(), p.getDescription(), p.isActive(), total, inService,
                inService - occupied, rate);
    }

    public static SpotDto toDto(ParkingSpot s, Boolean available) {
        return new SpotDto(s.getId(), s.getCode(), s.getParking().getId(), s.getParking().getName(), s.getLevel(),
                s.getType().name(), s.getType().getLabel(), s.getType().getMultiplier(), s.getStatus().name(),
                available);
    }

    public static ReservationDto toDto(Reservation r) {
        ParkingSpot s = r.getSpot();
        Parking p = s.getParking();
        User u = r.getUser();
        return new ReservationDto(r.getId(), r.getReference(), u.getId(), u.getFullName(), u.getEmail(), p.getId(),
                p.getName(), p.getAddress(), s.getId(), s.getCode(), s.getType().name(), r.getStartTime(),
                r.getEndTime(), r.getDurationHours(), r.getPrice(), r.getStatus().name(), r.getVehiclePlate(),
                r.getCreatedAt(), r.getCancelledAt(), r.getTicket() == null ? null : r.getTicket().getTicketNumber());
    }
}
