package com.parksmart.ui.service;

import com.parksmart.ui.model.PriceQuote;
import com.parksmart.ui.model.Ticket;
import com.parksmart.ui.model.ValidationOutcome;
import com.parksmart.ui.soap.generated.ParkingService;
import com.parksmart.ui.soap.generated.ParkingSoapService;
import com.parksmart.ui.soap.generated.ReservationFault;
import com.parksmart.ui.soap.generated.ReservationRequest;
import com.parksmart.ui.soap.generated.TicketInfo;
import com.parksmart.ui.soap.generated.ValidationResult;
import com.parksmart.ui.util.UiConfig;
import jakarta.xml.ws.BindingProvider;
import jakarta.xml.ws.WebServiceException;

import javax.xml.datatype.DatatypeConfigurationException;
import javax.xml.datatype.DatatypeConstants;
import javax.xml.datatype.DatatypeFactory;
import javax.xml.datatype.XMLGregorianCalendar;
import java.net.URL;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.List;

/**
 * Client du service SOAP. Il utilise le PROXY généré par wsimport à partir du WSDL
 * (classes du package com.parksmart.ui.soap.generated) : l'appel {@code port.calculatePrice(...)}
 * ressemble à un appel local, mais produit une requête SOAP/HTTP vers le serveur.
 */
public final class SoapReservationClient {

    private static ParkingSoapService port;

    private SoapReservationClient() {
    }

    /** Création paresseuse du proxy (le WSDL est lu une seule fois au premier appel). */
    private static synchronized ParkingSoapService port() {
        if (port == null) {
            try {
                ParkingService service = new ParkingService(new URL(UiConfig.soapUrl() + "?wsdl"));
                port = service.getParkingServicePort();
                ((BindingProvider) port).getRequestContext()
                        .put(BindingProvider.ENDPOINT_ADDRESS_PROPERTY, UiConfig.soapUrl());
            } catch (Exception e) {
                throw new ApiException(0, "SOAP_UNREACHABLE",
                        "Service SOAP injoignable (" + UiConfig.soapUrl() + "?wsdl).", List.of());
            }
        }
        return port;
    }

    /** Opération SOAP calculatePrice. */
    public static PriceQuote calculatePrice(long parkingId, int durationHours, String spotType) {
        try {
            var q = port().calculatePrice(parkingId, durationHours, spotType);
            return new PriceQuote(q.getParkingName(), q.getSpotType(), q.getDurationHours(), q.getHourlyRate(),
                    q.getDailyRate(), q.getMultiplier(), q.getBasePrice(), q.getTotalPrice(), q.getExplanation());
        } catch (ReservationFault f) {
            throw fault(f);
        } catch (WebServiceException e) {
            throw unreachable(e);
        }
    }

    /** Opération SOAP validateReservation. */
    public static ValidationOutcome validateReservation(Long userId, long spotId, LocalDateTime start, int duration,
                                                        String plate) {
        try {
            ReservationRequest req = new ReservationRequest();
            req.setUserId(userId);
            req.setSpotId(spotId);
            req.setStartTime(toXml(start));
            req.setDurationHours(duration);
            req.setVehiclePlate(plate == null || plate.isBlank() ? null : plate);
            ValidationResult r = port().validateReservation(req);
            return new ValidationOutcome(r.isValid(), List.copyOf(r.getError()), fromXml(r.getEndTime()),
                    r.getEstimatedPrice());
        } catch (ReservationFault f) {
            throw fault(f);
        } catch (WebServiceException e) {
            throw unreachable(e);
        }
    }

    /** Opération SOAP generateTicket (le QR Code arrive en base64Binary dans la réponse SOAP). */
    public static Ticket generateTicket(long reservationId) {
        try {
            TicketInfo t = port().generateTicket(reservationId);
            return new Ticket(t.getTicketNumber(), t.getReservationId(), t.getReservationReference(),
                    t.getParkingName(), t.getParkingAddress(), t.getSpotCode(), fromXml(t.getStartTime()),
                    fromXml(t.getEndTime()), t.getVehiclePlate(), t.getPrice(), t.getReservationStatus(),
                    fromXml(t.getIssuedAt()), fromXml(t.getValidUntil()), t.isValid(), t.getQrContent(),
                    t.getQrCodePng() == null ? null : Base64.getEncoder().encodeToString(t.getQrCodePng()));
        } catch (ReservationFault f) {
            throw fault(f);
        } catch (WebServiceException e) {
            throw unreachable(e);
        }
    }

    // ------------------------------------------------------------------ conversions

    private static ApiException fault(ReservationFault f) {
        var info = f.getFaultInfo();
        return new ApiException(500, info == null ? "SOAP_FAULT" : info.getCode(),
                info == null ? f.getMessage() : info.getMessage(), info == null ? List.of() : info.getDetail());
    }

    private static ApiException unreachable(WebServiceException e) {
        synchronized (SoapReservationClient.class) {
            port = null; // nouvel essai de connexion au prochain appel
        }
        return new ApiException(0, "SOAP_UNREACHABLE", "Service SOAP indisponible : " + e.getMessage(), List.of());
    }

    static XMLGregorianCalendar toXml(LocalDateTime d) {
        try {
            // Format xs:dateTime complet (LocalDateTime.toString() omet les secondes nulles : « 10:00 » serait invalide)
            XMLGregorianCalendar c = DatatypeFactory.newInstance().newXMLGregorianCalendar(
                    d.format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss")));
            c.setTimezone(DatatypeConstants.FIELD_UNDEFINED);
            return c;
        } catch (DatatypeConfigurationException e) {
            throw new IllegalStateException(e);
        }
    }

    static LocalDateTime fromXml(XMLGregorianCalendar c) {
        if (c == null) return null;
        return LocalDateTime.of(c.getYear(), c.getMonth(), c.getDay(), c.getHour(), c.getMinute(),
                c.getSecond() == DatatypeConstants.FIELD_UNDEFINED ? 0 : c.getSecond());
    }
}
