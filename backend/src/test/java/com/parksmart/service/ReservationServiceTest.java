package com.parksmart.service;

import com.parksmart.TestSupport;
import com.parksmart.dto.ReservationDto;
import com.parksmart.dto.ReservationRequest;
import com.parksmart.dto.TicketDto;
import com.parksmart.exception.AccessDeniedException;
import com.parksmart.exception.BusinessValidationException;
import com.parksmart.exception.ConflictException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Règles métier des réservations (création, conflits, annulation, concurrence, ticket). */
class ReservationServiceTest {

    private final TestSupport t = TestSupport.withData();
    private final ReservationService service = t.ctx.reservationService;
    private final LocalDateTime tomorrow10h = LocalDateTime.now().plusDays(1).withHour(10).withMinute(0).withSecond(0).withNano(0);

    @Test
    void creationAvecPrixReferenceEtTicket() {
        ReservationDto r = service.create(t.driver(), new ReservationRequest(t.centreSpot1, tomorrow10h, 2, "215 tu 4521", null));
        assertNotNull(r.id());
        assertTrue(r.reference().matches("RES\\d{6}"));
        assertEquals("CONFIRMEE", r.status());
        assertEquals(new BigDecimal("5.00"), r.price());
        assertEquals(tomorrow10h.plusHours(2), r.endTime());
        assertEquals("215 TU 4521", r.vehiclePlate());
        assertNotNull(r.ticketNumber(), "règle 6 : ticket généré à la confirmation");
    }

    @Test
    void chevauchementRefuseAvec409() {
        service.create(t.driver(), new ReservationRequest(t.centreSpot1, tomorrow10h, 3, null, null));
        ConflictException e = assertThrows(ConflictException.class, () ->
                service.create(t.driver2(), new ReservationRequest(t.centreSpot1, tomorrow10h.plusHours(2), 2, null, null)));
        assertEquals(409, e.getHttpStatus());
        assertEquals("RESERVATION_CONFLICT", e.getCode());
    }

    @Test
    void periodesAdjacentesAutorisees() {
        service.create(t.driver(), new ReservationRequest(t.centreSpot1, tomorrow10h, 2, null, null));
        // [10h,12h[ puis [12h,14h[ : pas de chevauchement
        ReservationDto second = service.create(t.driver2(), new ReservationRequest(t.centreSpot1, tomorrow10h.plusHours(2), 2, null, null));
        assertEquals("CONFIRMEE", second.status());
    }

    @Test
    void annulationConserveHistoriqueEtLibereLaPlace() {
        ReservationDto r = service.create(t.driver(), new ReservationRequest(t.centreSpot1, tomorrow10h, 2, null, null));
        ReservationDto cancelled = service.cancel(t.driver(), r.id());
        assertEquals("ANNULEE", cancelled.status());
        assertNotNull(cancelled.cancelledAt());
        // règle 5 : toujours présente dans l'historique
        assertEquals(1, service.search(t.driverId, null, "ANNULEE").size());
        // la place est de nouveau réservable sur la même période
        assertEquals("CONFIRMEE", service.create(t.driver2(),
                new ReservationRequest(t.centreSpot1, tomorrow10h, 2, null, null)).status());
        // double annulation refusée
        assertThrows(ConflictException.class, () -> service.cancel(t.driver(), r.id()));
    }

    @Test
    void validationDesDonnees() {
        BusinessValidationException e = assertThrows(BusinessValidationException.class, () ->
                service.create(t.driver(), new ReservationRequest(null, LocalDateTime.now().minusDays(1), 0, "@@", null)));
        assertEquals(400, e.getHttpStatus());
        assertEquals(4, e.getDetails().size(), e.getDetails().toString()); // place, passé, durée, immatriculation
    }

    @Test
    void unConducteurNeVoitPasLesReservationsDesAutres() {
        ReservationDto r = service.create(t.driver(), new ReservationRequest(t.centreSpot1, tomorrow10h, 2, null, null));
        assertThrows(AccessDeniedException.class, () -> service.get(t.driver2(), r.id()));
        assertThrows(AccessDeniedException.class, () -> service.cancel(t.driver2(), r.id()));
        assertEquals(r.id(), service.get(t.admin(), r.id()).id()); // l'administrateur voit tout
    }

    @Test
    void modificationRecalculeLePrixEtVerifieLesConflits() {
        ReservationDto a = service.create(t.driver(), new ReservationRequest(t.centreSpot1, tomorrow10h, 2, null, null));
        service.create(t.driver2(), new ReservationRequest(t.centreSpot2, tomorrow10h, 2, null, null));
        ReservationDto updated = service.update(t.driver(), a.id(), new ReservationRequest(null, null, 4, null, null));
        assertEquals(new BigDecimal("10.00"), updated.price());
        assertThrows(ConflictException.class, () ->
                service.update(t.driver(), a.id(), new ReservationRequest(t.centreSpot2, null, null, null, null)));
    }

    @Test
    void validationSoapSansEnregistrement() {
        ValidationReport ok = service.validate(t.driverId, t.centreEvSpot, tomorrow10h, 3, "215 TU 4521");
        assertTrue(ok.valid(), ok.errors().toString());
        assertEquals(new BigDecimal("9.38"), ok.estimatedPrice());
        assertEquals(0, service.search(null, null, null).size(), "validate n'enregistre rien");
        ValidationReport ko = service.validate(999L, 999L, LocalDateTime.now().minusDays(2), 100, null);
        assertFalse(ko.valid());
        assertTrue(ko.errors().size() >= 3);
    }

    /**
     * Concurrence : 8 conducteurs réservent EXACTEMENT la même place au même moment.
     * Grâce au verrou pessimiste dans la transaction, une seule réservation doit réussir.
     */
    @Test
    void reservationsConcurrentesUneSeuleReussit() throws Exception {
        int threads = 8;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch start = new CountDownLatch(1);
        List<String> outcomes = Collections.synchronizedList(new ArrayList<>());
        for (int i = 0; i < threads; i++) {
            pool.submit(() -> {
                try {
                    start.await();
                    service.create(t.driver(), new ReservationRequest(t.medinaSpot1, tomorrow10h, 2, null, null));
                    outcomes.add("OK");
                } catch (ConflictException e) {
                    outcomes.add("CONFLIT");
                } catch (Exception e) {
                    outcomes.add("ERREUR " + e);
                }
                return null;
            });
        }
        start.countDown();
        pool.shutdown();
        assertTrue(pool.awaitTermination(60, TimeUnit.SECONDS));
        assertEquals(1, outcomes.stream().filter("OK"::equals).count(), outcomes.toString());
        assertEquals(threads - 1, outcomes.stream().filter("CONFLIT"::equals).count(), outcomes.toString());
        assertEquals(1, service.search(null, t.medinaId, "CONFIRMEE").size());
    }

    @Test
    void ticketAvecQrCodeLisible() {
        ReservationDto r = service.create(t.driver(), new ReservationRequest(t.centreSpot1, tomorrow10h, 2, null, null));
        TicketDto ticket = t.ctx.ticketService.getByReservation(t.driver(), r.id());
        assertTrue(ticket.valid());
        byte[] png = java.util.Base64.getDecoder().decode(ticket.qrCodePngBase64());
        String decoded = t.ctx.qrCodeService.decode(png);
        assertEquals(ticket.qrContent(), decoded);
        assertTrue(decoded.startsWith("PARKSMART|TCK-"));
        assertFalse(decoded.contains("Driver"), "aucune donnée personnelle dans le QR Code");
        assertEquals(r.id(), t.ctx.ticketService.verify(decoded).reservationId());
    }

    @Test
    void planificateurPasseLesReservationsEchuesEnTerminee() {
        ReservationDto r = service.create(t.driver(), new ReservationRequest(t.centreSpot1, tomorrow10h, 2, null, null));
        t.ctx.tm.run(() -> t.ctx.reservationRepository.findById(r.id()).orElseThrow()
                .setEndTime(LocalDateTime.now().minusMinutes(5)));
        assertEquals(1, service.completeExpiredReservations());
        assertEquals("TERMINEE", service.get(t.admin(), r.id()).status());
    }
}
