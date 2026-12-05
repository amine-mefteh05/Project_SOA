package com.parksmart.service;

import com.parksmart.TestSupport;
import com.parksmart.dto.ReservationRequest;
import com.parksmart.dto.StatsDto;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;

class StatisticsServiceTest {

    @Test
    void statistiquesCalculeesDepuisLaBase() {
        TestSupport t = TestSupport.withData();
        LocalDateTime now = LocalDateTime.now();
        // une réservation en cours (occupation) + une future annulée
        t.ctx.reservationService.create(t.driver(), new ReservationRequest(t.centreSpot1, now.minusMinutes(5), 2, null, null));
        var cancelled = t.ctx.reservationService.create(t.driver(), new ReservationRequest(t.centreSpot2, now.plusDays(1), 2, null, null));
        t.ctx.reservationService.cancel(t.driver(), cancelled.id());

        StatsDto s = t.ctx.statisticsService.compute();
        assertEquals(2, s.totalParkings());
        assertEquals(4, s.totalSpots());
        assertEquals(1, s.occupiedSpotsNow());
        assertEquals(3, s.availableSpotsNow());
        assertEquals(1, s.confirmedReservations());
        assertEquals(1, s.cancelledReservations());
        assertEquals(new BigDecimal("5.00"), s.estimatedRevenue()); // l'annulée n'est pas comptée
        assertEquals(25.0, s.occupancyRate());
        assertEquals(2, s.totalDrivers());
        assertEquals(14, s.lastDays().size());
    }
}
