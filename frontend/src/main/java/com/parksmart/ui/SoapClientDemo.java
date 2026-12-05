package com.parksmart.ui;

import com.parksmart.ui.model.PriceQuote;
import com.parksmart.ui.model.Ticket;
import com.parksmart.ui.model.ValidationOutcome;
import com.parksmart.ui.service.ApiException;
import com.parksmart.ui.service.SoapReservationClient;

import java.time.LocalDateTime;

/**
 * Démonstration CONSOLE du client SOAP (à montrer dans la vidéo).
 * Affiche les enveloppes SOAP réellement échangées grâce au « dump » de JAX-WS.
 * <pre>mvn -q -pl frontend exec:java -Dexec.mainClass=com.parksmart.ui.SoapClientDemo -Dexec.args="77 82"</pre>
 * Arguments facultatifs : id d'une réservation confirmée, id d'une réservation annulée.
 */
public final class SoapClientDemo {

    private SoapClientDemo() {
    }

    public static void main(String[] args) {
        boolean dump = !"--quiet".equals(args.length > 0 ? args[args.length - 1] : "");
        if (dump) {
            System.setProperty("com.sun.xml.ws.transport.http.client.HttpTransportPipe.dump", "true");
            System.setProperty("com.sun.xml.ws.transport.http.client.HttpTransportPipe.dumpTreshold", "1200");
        }
        long confirmed = args.length > 0 && args[0].matches("\\d+") ? Long.parseLong(args[0]) : 1;
        long cancelled = args.length > 1 && args[1].matches("\\d+") ? Long.parseLong(args[1]) : 999_999;

        title("1. calculatePrice(parkingId=1, durationHours=3, spotType=ELECTRIQUE)");
        PriceQuote q = SoapReservationClient.calculatePrice(1, 3, "ELECTRIQUE");
        System.out.println("   → " + q.totalPrice() + " TND  (" + q.explanation() + ")");

        title("2. validateReservation(spotId=5, demain 10:00, 2 h)");
        ValidationOutcome v = SoapReservationClient.validateReservation(2L, 5,
                LocalDateTime.now().plusDays(1).withHour(10).withMinute(0).withSecond(0).withNano(0), 2, "215 TU 4521");
        System.out.println("   → valide = " + v.valid() + ", prix estimé = " + v.estimatedPrice() + ", erreurs = " + v.errors());

        title("3. validateReservation avec des données invalides");
        ValidationOutcome bad = SoapReservationClient.validateReservation(null, 424242, LocalDateTime.now().minusDays(1), 99, "@@");
        System.out.println("   → valide = " + bad.valid());
        bad.errors().forEach(e -> System.out.println("     - " + e));

        title("4. generateTicket(reservationId=" + confirmed + ")");
        try {
            Ticket t = SoapReservationClient.generateTicket(confirmed);
            System.out.println("   → ticket " + t.ticketNumber() + " | " + t.parkingName() + " place " + t.spotCode()
                    + " | QR = " + t.qrContent() + " | image PNG " + (t.qrCodePngBase64() == null ? 0 : t.qrCodePngBase64().length()) + " car. base64");
        } catch (ApiException e) {
            System.out.println("   → SOAP Fault " + e.getCode() + " : " + e.getMessage());
        }

        title("5. generateTicket(reservationId=" + cancelled + ") → SOAP Fault attendu");
        try {
            SoapReservationClient.generateTicket(cancelled);
            System.out.println("   → (aucun fault)");
        } catch (ApiException e) {
            System.out.println("   → SOAP Fault reçu : code = " + e.getCode() + " | message = " + e.getMessage());
        }
    }

    private static void title(String t) {
        System.out.println();
        System.out.println("=== " + t + " ===");
    }
}
