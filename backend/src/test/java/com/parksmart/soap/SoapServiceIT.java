package com.parksmart.soap;

import com.parksmart.TestSupport;
import com.parksmart.dto.ReservationDto;
import com.parksmart.soap.types.PriceQuote;
import com.parksmart.soap.types.ReservationRequest;
import com.parksmart.soap.types.TicketInfo;
import com.parksmart.soap.types.ValidationResult;
import jakarta.xml.ws.Service;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import javax.xml.namespace.QName;
import java.io.InputStream;
import java.math.BigDecimal;
import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Test d'intégration SOAP : le service est réellement publié (Endpoint.publish) sur un port libre,
 * puis consommé par un client JAX-WS construit à partir du WSDL (échanges SOAP réels sur HTTP).
 */
class SoapServiceIT {

    private static TestSupport t;
    private static SoapServer server;
    private static ParkingSoapService client;
    private static String address;

    @BeforeAll
    static void publish() throws Exception {
        t = TestSupport.withData();
        address = "http://localhost:" + TestSupport.freePort() + "/ws/parking";
        server = new SoapServer(address, t.ctx.soapImplementation());
        server.start();
        Service service = Service.create(new URL(address + "?wsdl"), new QName(SoapNamespaces.NS, "ParkingService"));
        client = service.getPort(new QName(SoapNamespaces.NS, "ParkingServicePort"), ParkingSoapService.class);
    }

    @AfterAll
    static void stop() {
        server.stop();
        t.ctx.close();
    }

    @Test
    void wsdlPublieEtConsultable() throws Exception {
        try (InputStream in = URI.create(address + "?wsdl").toURL().openStream()) {
            String wsdl = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            assertTrue(wsdl.contains("operation name=\"validateReservation\""));
            assertTrue(wsdl.contains("operation name=\"calculatePrice\""));
            assertTrue(wsdl.contains("operation name=\"generateTicket\""));
            assertTrue(wsdl.contains("ReservationFault"));
        }
    }

    @Test
    void calculatePrice() throws Exception {
        PriceQuote q = client.calculatePrice(t.centreId, 3, "ELECTRIQUE");
        assertEquals(new BigDecimal("9.38"), q.getTotalPrice());
        assertEquals(new BigDecimal("7.50"), q.getBasePrice());
        assertEquals("TND", q.getCurrency());
    }

    @Test
    void validateReservationValideEtInvalide() throws Exception {
        ReservationRequest ok = new ReservationRequest();
        ok.setUserId(t.driverId);
        ok.setSpotId(t.centreSpot2);
        ok.setStartTime(LocalDateTime.now().plusDays(2).withNano(0));
        ok.setDurationHours(2);
        ValidationResult r = client.validateReservation(ok);
        assertTrue(r.isValid(), r.getErrors().toString());
        assertEquals(new BigDecimal("5.00"), r.getEstimatedPrice());

        ReservationRequest ko = new ReservationRequest();
        ko.setSpotId(424242L);
        ko.setStartTime(LocalDateTime.now().minusDays(3));
        ko.setDurationHours(0);
        ValidationResult r2 = client.validateReservation(ko);
        assertFalse(r2.isValid());
        assertTrue(r2.getErrors().size() >= 3, r2.getErrors().toString());
    }

    @Test
    void generateTicketPourReservationConfirmee() throws Exception {
        ReservationDto res = t.ctx.reservationService.create(t.driver(),
                new com.parksmart.dto.ReservationRequest(t.centreSpot1, LocalDateTime.now().plusDays(3), 2, null, null));
        TicketInfo ticket = client.generateTicket(res.id());
        assertEquals(res.ticketNumber(), ticket.getTicketNumber());
        assertTrue(ticket.isValid());
        assertNotNull(ticket.getQrCodePng());
        assertEquals(ticket.getQrContent(), t.ctx.qrCodeService.decode(ticket.getQrCodePng()));
        // idempotent : un second appel renvoie le même ticket
        assertEquals(ticket.getTicketNumber(), client.generateTicket(res.id()).getTicketNumber());
    }

    @Test
    void soapFaultPersonnalise() {
        ReservationFault notFound = assertThrows(ReservationFault.class, () -> client.generateTicket(987654L));
        assertEquals("RESERVATION_NOT_FOUND", notFound.getFaultInfo().getCode());

        ReservationFault badDuration = assertThrows(ReservationFault.class, () -> client.calculatePrice(t.centreId, 100, null));
        assertEquals("VALIDATION_ERROR", badDuration.getFaultInfo().getCode());

        ReservationDto res = t.ctx.reservationService.create(t.driver(),
                new com.parksmart.dto.ReservationRequest(t.centreSpot2, LocalDateTime.now().plusDays(4), 1, null, null));
        t.ctx.reservationService.cancel(t.driver(), res.id());
        ReservationFault cancelled = assertThrows(ReservationFault.class, () -> client.generateTicket(res.id()));
        assertEquals("RESERVATION_NOT_CONFIRMED", cancelled.getFaultInfo().getCode());
    }
}
