package com.parksmart.repository;

import com.parksmart.TestSupport;
import com.parksmart.model.Parking;
import com.parksmart.model.ParkingSpot;
import com.parksmart.model.Reservation;
import com.parksmart.model.ReservationStatus;
import com.parksmart.model.Role;
import com.parksmart.model.SpotStatus;
import com.parksmart.model.SpotType;
import com.parksmart.model.Ticket;
import com.parksmart.model.User;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests de persistance JPA : Create / Read / Update / Delete et relations entre entités. */
class PersistenceCrudTest {

    private final TestSupport t = TestSupport.withData();
    private final TransactionManager tm = t.ctx.tm;

    @Test
    void crudParkingAvecCascadeSurLesPlaces() {
        // CREATE
        Long id = tm.inTransaction(() -> {
            Parking p = new Parking();
            p.setCode("PARK099");
            p.setName("Parking CRUD");
            p.setAddress("Rue du test");
            p.setCity("Sfax");
            p.setZone("Test");
            p.setHourlyRate(new BigDecimal("1.00"));
            p.setDailyRate(new BigDecimal("5.00"));
            p.addSpot(new ParkingSpot("Z-01", 0, SpotType.STANDARD));
            p.addSpot(new ParkingSpot("Z-02", 1, SpotType.PMR));
            t.ctx.parkingRepository.save(p);
            return p.getId();
        });
        assertNotNull(id);

        // READ (relation 1-N parking -> places)
        tm.run(() -> {
            Parking p = t.ctx.parkingRepository.findById(id).orElseThrow();
            assertEquals(2, p.getSpots().size());
            assertEquals("PARK099", t.ctx.parkingRepository.findByCode("PARK099").orElseThrow().getCode());
            assertTrue(p.getSpots().stream().allMatch(s -> s.getParking() == p));
        });

        // UPDATE (dirty checking)
        tm.run(() -> t.ctx.parkingRepository.findById(id).orElseThrow().setHourlyRate(new BigDecimal("1.20")));
        tm.run(() -> assertEquals(new BigDecimal("1.20"), t.ctx.parkingRepository.findById(id).orElseThrow().getHourlyRate()));

        // DELETE (cascade : les places sont supprimées avec le parking)
        long spotsBefore = tm.inTransaction(t.ctx.spotRepository::count);
        tm.run(() -> t.ctx.parkingRepository.delete(t.ctx.parkingRepository.findById(id).orElseThrow()));
        tm.run(() -> {
            assertTrue(t.ctx.parkingRepository.findById(id).isEmpty());
            assertEquals(spotsBefore - 2, t.ctx.spotRepository.count());
        });
    }

    @Test
    void crudUtilisateurEtContrainteUnicite() {
        Long id = tm.inTransaction(() -> t.ctx.userRepository.save(
                new User("Nouvel Utilisateur", "nouveau@test.tn", "$2a$10$hash", null, Role.DRIVER)).getId());
        tm.run(() -> assertEquals("Nouvel Utilisateur", t.ctx.userRepository.findByEmail("NOUVEAU@test.tn").orElseThrow().getFullName()));
        tm.run(() -> t.ctx.userRepository.findById(id).orElseThrow().setActive(false));
        tm.run(() -> assertFalse(t.ctx.userRepository.findById(id).orElseThrow().isActive()));
        // e-mail unique (contrainte de la base)
        assertThrows(RuntimeException.class, () -> tm.run(() -> {
            t.ctx.userRepository.save(new User("Doublon", "nouveau@test.tn", "$2a$10$hash", null, Role.DRIVER));
            t.ctx.userRepository.flush();
        }));
        tm.run(() -> t.ctx.userRepository.delete(t.ctx.userRepository.findById(id).orElseThrow()));
        tm.run(() -> assertTrue(t.ctx.userRepository.findById(id).isEmpty()));
    }

    @Test
    void relationsReservationUtilisateurPlaceTicket() {
        Long resId = tm.inTransaction(() -> {
            User u = t.ctx.userRepository.findById(t.driverId).orElseThrow();
            ParkingSpot s = t.ctx.spotRepository.findById(t.centreSpot1).orElseThrow();
            Reservation r = new Reservation();
            r.setReference("RES900001");
            r.setUser(u);
            r.setSpot(s);
            r.setStartTime(LocalDateTime.now().plusDays(1));
            r.setEndTime(LocalDateTime.now().plusDays(1).plusHours(2));
            r.setDurationHours(2);
            r.setPrice(new BigDecimal("5.00"));
            t.ctx.reservationRepository.save(r);
            Ticket ticket = new Ticket();
            ticket.setTicketNumber("TCK-TEST-0001");
            ticket.setReservation(r);
            ticket.setQrToken("0123456789abcdef0123456789abcdef");
            ticket.setValidUntil(r.getEndTime());
            t.ctx.ticketRepository.save(ticket);
            return r.getId();
        });
        tm.run(() -> {
            Reservation r = t.ctx.reservationRepository.findDetailedById(resId).orElseThrow();
            assertEquals(ReservationStatus.CONFIRMEE, r.getStatus());
            assertEquals(t.driverId, r.getUser().getId());                  // N-1 réservation -> utilisateur
            assertEquals("PARK001", r.getSpot().getParking().getCode());     // N-1 réservation -> place -> parking
            assertEquals("TCK-TEST-0001", r.getTicket().getTicketNumber()); // 1-1 réservation <-> ticket
            assertEquals(1, t.ctx.reservationRepository.search(t.driverId, null, null).size());
            assertEquals(1, t.ctx.reservationRepository.countBySpot(t.centreSpot1));
        });
    }

    @Test
    void rechercheDesPlacesParFiltre() {
        tm.run(() -> {
            assertEquals(3, t.ctx.spotRepository.findByParking(t.centreId).size());
            assertEquals(1, t.ctx.spotRepository.search(null, SpotType.ELECTRIQUE, null).size());
            assertEquals(4, t.ctx.spotRepository.countByStatus(SpotStatus.EN_SERVICE));
        });
    }
}
