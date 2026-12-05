package com.parksmart.service;

import com.parksmart.dto.SpotDto;
import com.parksmart.dto.SpotRequest;
import com.parksmart.exception.BusinessValidationException;
import com.parksmart.exception.ConflictException;
import com.parksmart.exception.ResourceNotFoundException;
import com.parksmart.model.Parking;
import com.parksmart.model.ParkingSpot;
import com.parksmart.model.SpotStatus;
import com.parksmart.model.SpotType;
import com.parksmart.repository.ParkingRepository;
import com.parksmart.repository.ParkingSpotRepository;
import com.parksmart.repository.ReservationRepository;
import com.parksmart.repository.TransactionManager;

import java.util.ArrayList;
import java.util.List;

/** Gestion des places de parking (CRUD). */
public class SpotService {

    private final TransactionManager tm;
    private final ParkingSpotRepository spots;
    private final ParkingRepository parkings;
    private final ReservationRepository reservations;

    public SpotService(TransactionManager tm, ParkingSpotRepository spots, ParkingRepository parkings,
                       ReservationRepository reservations) {
        this.tm = tm;
        this.spots = spots;
        this.parkings = parkings;
        this.reservations = reservations;
    }

    public List<SpotDto> list(Long parkingId, String type, String status) {
        SpotType t = EnumParser.parse(SpotType.class, type, "type");
        SpotStatus s = EnumParser.parse(SpotStatus.class, status, "status");
        return tm.inTransaction(() -> spots.search(parkingId, t, s).stream().map(x -> DtoMapper.toDto(x, null)).toList());
    }

    public SpotDto get(Long id) {
        return tm.inTransaction(() -> DtoMapper.toDto(find(id), null));
    }

    public SpotDto create(SpotRequest req) {
        validate(req);
        return tm.inTransaction(() -> {
            Parking parking = parkings.findById(req.parkingId())
                    .orElseThrow(() -> new ResourceNotFoundException("Parking", req.parkingId()));
            String code = req.code().trim().toUpperCase();
            if (spots.existsByParkingAndCode(parking.getId(), code, null)) {
                throw new ConflictException("SPOT_CODE_USED", "La place " + code + " existe déjà dans ce parking.");
            }
            ParkingSpot spot = new ParkingSpot(code, req.level() == null ? 0 : req.level(),
                    req.type() == null ? SpotType.STANDARD : EnumParser.parse(SpotType.class, req.type(), "type"));
            if (req.status() != null) spot.setStatus(EnumParser.parse(SpotStatus.class, req.status(), "status"));
            parking.addSpot(spot);
            spots.save(spot);
            return DtoMapper.toDto(spot, null);
        });
    }

    public SpotDto update(Long id, SpotRequest req) {
        validate(req);
        return tm.inTransaction(() -> {
            ParkingSpot spot = find(id);
            if (!spot.getParking().getId().equals(req.parkingId())) {
                throw new BusinessValidationException("Une place ne peut pas être déplacée vers un autre parking.");
            }
            String code = req.code().trim().toUpperCase();
            if (spots.existsByParkingAndCode(req.parkingId(), code, id)) {
                throw new ConflictException("SPOT_CODE_USED", "La place " + code + " existe déjà dans ce parking.");
            }
            spot.setCode(code);
            if (req.level() != null) spot.setLevel(req.level());
            if (req.type() != null) spot.setType(EnumParser.parse(SpotType.class, req.type(), "type"));
            if (req.status() != null) spot.setStatus(EnumParser.parse(SpotStatus.class, req.status(), "status"));
            return DtoMapper.toDto(spot, null);
        });
    }

    public void delete(Long id) {
        tm.run(() -> {
            ParkingSpot spot = find(id);
            if (reservations.countBySpot(id) > 0) {
                throw new ConflictException("SPOT_HAS_RESERVATIONS",
                        "Cette place possède des réservations : passez-la HORS_SERVICE au lieu de la supprimer.");
            }
            spot.getParking().getSpots().remove(spot); // orphanRemoval → DELETE
        });
    }

    private ParkingSpot find(Long id) {
        return spots.findById(id).orElseThrow(() -> new ResourceNotFoundException("Place", id));
    }

    private static void validate(SpotRequest r) {
        if (r == null) throw new BusinessValidationException("Corps de requête manquant.");
        List<String> errors = new ArrayList<>();
        if (r.parkingId() == null) errors.add("parkingId est obligatoire.");
        if (r.code() == null || !r.code().trim().matches("[A-Za-z0-9-]{1,10}")) {
            errors.add("Le code de place est obligatoire (1 à 10 caractères : lettres, chiffres, tiret).");
        }
        if (r.level() != null && (r.level() < -5 || r.level() > 20)) errors.add("Niveau invalide (-5 à 20).");
        if (!errors.isEmpty()) throw new BusinessValidationException(errors);
    }
}
