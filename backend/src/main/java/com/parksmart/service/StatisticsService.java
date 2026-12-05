package com.parksmart.service;

import com.parksmart.dto.StatsDto;
import com.parksmart.model.Parking;
import com.parksmart.model.ParkingSpot;
import com.parksmart.model.Reservation;
import com.parksmart.model.ReservationStatus;
import com.parksmart.model.Role;
import com.parksmart.model.SpotStatus;
import com.parksmart.repository.ParkingRepository;
import com.parksmart.repository.ParkingSpotRepository;
import com.parksmart.repository.ReservationRepository;
import com.parksmart.repository.TransactionManager;
import com.parksmart.repository.UserRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Indicateurs du tableau de bord administrateur, calculés à partir de la base de données. */
public class StatisticsService {

    private final TransactionManager tm;
    private final ParkingRepository parkings;
    private final ParkingSpotRepository spots;
    private final ReservationRepository reservations;
    private final UserRepository users;

    public StatisticsService(TransactionManager tm, ParkingRepository parkings, ParkingSpotRepository spots,
                             ReservationRepository reservations, UserRepository users) {
        this.tm = tm;
        this.parkings = parkings;
        this.spots = spots;
        this.reservations = reservations;
        this.users = users;
    }

    public StatsDto compute() {
        return tm.inTransaction(() -> {
            LocalDateTime now = LocalDateTime.now();
            Set<Long> occupied = reservations.findOccupiedSpotIds(null, now, now.plusMinutes(1));
            List<Parking> all = parkings.findAll();

            long totalSpots = spots.count();
            long inService = spots.countByStatus(SpotStatus.EN_SERVICE);
            long occupiedNow = 0;
            Map<Long, Object[]> perParkingRes = new HashMap<>();
            for (Object[] row : reservations.statsPerParking()) perParkingRes.put((Long) row[0], row);

            List<StatsDto.ParkingStatsDto> perParking = new ArrayList<>();
            for (Parking p : all) {
                long total = p.getSpots().size();
                long service = p.getSpots().stream().filter(s -> s.getStatus() == SpotStatus.EN_SERVICE).count();
                long occ = p.getSpots().stream().map(ParkingSpot::getId).filter(occupied::contains).count();
                occupiedNow += occ;
                Object[] row = perParkingRes.get(p.getId());
                perParking.add(new StatsDto.ParkingStatsDto(p.getId(), p.getCode(), p.getName(), total, occ,
                        percent(occ, service), row == null ? 0 : (Long) row[1],
                        row == null ? BigDecimal.ZERO : (BigDecimal) row[2]));
            }

            // Activité de J-6 à J+7 (réservations non annulées par jour de début)
            LocalDate today = LocalDate.now();
            LocalDate from = today.minusDays(6);
            Map<LocalDate, long[]> counts = new HashMap<>();
            Map<LocalDate, BigDecimal> revenue = new HashMap<>();
            for (Reservation r : reservations.findStartingSince(from.atStartOfDay())) {
                if (r.getStatus() == ReservationStatus.ANNULEE) continue;
                LocalDate d = r.getStartTime().toLocalDate();
                counts.computeIfAbsent(d, k -> new long[1])[0]++;
                revenue.merge(d, r.getPrice(), BigDecimal::add);
            }
            List<StatsDto.DailyStatsDto> days = new ArrayList<>();
            for (LocalDate d = from; !d.isAfter(today.plusDays(7)); d = d.plusDays(1)) {
                days.add(new StatsDto.DailyStatsDto(d.toString(), counts.getOrDefault(d, new long[1])[0],
                        revenue.getOrDefault(d, BigDecimal.ZERO)));
            }

            long confirmed = reservations.countByStatus(ReservationStatus.CONFIRMEE);
            long cancelled = reservations.countByStatus(ReservationStatus.ANNULEE);
            long completed = reservations.countByStatus(ReservationStatus.TERMINEE);
            return new StatsDto(all.size(), all.stream().filter(Parking::isActive).count(), totalSpots, inService,
                    totalSpots - inService, inService - occupiedNow, occupiedNow, confirmed, cancelled, completed,
                    confirmed + cancelled + completed, reservations.sumRevenue(), percent(occupiedNow, inService),
                    users.countByRole(Role.DRIVER), perParking, days);
        });
    }

    private static double percent(long part, long total) {
        return total == 0 ? 0 : Math.round(part * 1000.0 / total) / 10.0;
    }
}
