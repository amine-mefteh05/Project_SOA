package com.parksmart.soap;

import com.parksmart.dto.TicketDto;
import com.parksmart.exception.ParkSmartException;
import com.parksmart.service.ParkingService;
import com.parksmart.service.PriceCalculation;
import com.parksmart.service.ReservationService;
import com.parksmart.service.TicketService;
import com.parksmart.service.ValidationReport;
import com.parksmart.soap.types.PriceQuote;
import com.parksmart.soap.types.ReservationFaultInfo;
import com.parksmart.soap.types.ReservationRequest;
import com.parksmart.soap.types.TicketInfo;
import com.parksmart.soap.types.ValidationResult;
import jakarta.jws.WebService;

import java.time.LocalDateTime;
import java.util.Base64;
import java.util.List;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * IMPLÉMENTATION du service SOAP. Elle ne contient aucune règle métier :
 * elle délègue à la couche service (partagée avec l'API REST) et convertit
 * les exceptions métier en SOAP Fault {@link ReservationFault}.
 */
@WebService(endpointInterface = "com.parksmart.soap.ParkingSoapService",
        serviceName = "ParkingService",
        portName = "ParkingServicePort",
        targetNamespace = SoapNamespaces.NS)
public class ParkingSoapServiceImpl implements ParkingSoapService {

    private static final Logger LOG = Logger.getLogger(ParkingSoapServiceImpl.class.getName());

    private final ReservationService reservationService;
    private final ParkingService parkingService;
    private final TicketService ticketService;

    public ParkingSoapServiceImpl(ReservationService reservationService, ParkingService parkingService,
                                  TicketService ticketService) {
        this.reservationService = reservationService;
        this.parkingService = parkingService;
        this.ticketService = ticketService;
    }

    @Override
    public ValidationResult validateReservation(ReservationRequest request) throws ReservationFault {
        if (request == null) {
            throw new ReservationFault("La requête de réservation est vide.",
                    new ReservationFaultInfo("INVALID_REQUEST", "L'élément reservationRequest est obligatoire.", List.of()));
        }
        LOG.info(() -> "[SOAP] validateReservation spotId=" + request.getSpotId() + " start=" + request.getStartTime()
                + " duration=" + request.getDurationHours());
        ValidationReport report = call(() -> reservationService.validate(request.getUserId(), request.getSpotId(),
                request.getStartTime(), request.getDurationHours(), request.getVehiclePlate()));
        ValidationResult result = new ValidationResult();
        result.setValid(report.valid());
        result.setErrors(report.errors());
        result.setParkingName(report.parkingName());
        result.setSpotCode(report.spotCode());
        result.setEndTime(report.endTime());
        result.setEstimatedPrice(report.estimatedPrice());
        result.setCheckedAt(LocalDateTime.now().withNano(0));
        return result;
    }

    @Override
    public PriceQuote calculatePrice(long parkingId, int durationHours, String spotType) throws ReservationFault {
        LOG.info(() -> "[SOAP] calculatePrice parkingId=" + parkingId + " duration=" + durationHours + " type=" + spotType);
        PriceCalculation c = call(() -> parkingService.quote(parkingId, spotType, durationHours));
        String parkingName = call(() -> parkingService.get(parkingId).name());
        PriceQuote q = new PriceQuote();
        q.setParkingId(parkingId);
        q.setParkingName(parkingName);
        q.setSpotType(spotType == null || spotType.isBlank() ? "STANDARD" : spotType.trim().toUpperCase());
        q.setDurationHours(c.durationHours());
        q.setHourlyRate(c.hourlyRate());
        q.setDailyRate(c.dailyRate());
        q.setMultiplier(c.multiplier());
        q.setFullDays(c.fullDays());
        q.setRemainingHours(c.remainingHours());
        q.setBasePrice(c.basePrice());
        q.setTotalPrice(c.totalPrice());
        q.setCurrency(c.currency());
        q.setExplanation(c.explanation());
        return q;
    }

    @Override
    public TicketInfo generateTicket(long reservationId) throws ReservationFault {
        LOG.info(() -> "[SOAP] generateTicket reservationId=" + reservationId);
        TicketDto t = call(() -> ticketService.generateForReservation(reservationId));
        TicketInfo info = new TicketInfo();
        info.setTicketNumber(t.ticketNumber());
        info.setReservationId(t.reservationId());
        info.setReservationReference(t.reservationReference());
        info.setParkingName(t.parkingName());
        info.setParkingAddress(t.parkingAddress());
        info.setSpotCode(t.spotCode());
        info.setStartTime(t.startTime());
        info.setEndTime(t.endTime());
        info.setVehiclePlate(t.vehiclePlate());
        info.setPrice(t.price());
        info.setCurrency("TND");
        info.setReservationStatus(t.reservationStatus());
        info.setIssuedAt(t.issuedAt());
        info.setValidUntil(t.validUntil());
        info.setValid(t.valid());
        info.setQrContent(t.qrContent());
        info.setQrCodePng(t.qrCodePngBase64() == null ? null : Base64.getDecoder().decode(t.qrCodePngBase64()));
        return info;
    }

    /** Exécute un appel métier et traduit les exceptions en SOAP Fault. */
    private <T> T call(Supplier<T> action) throws ReservationFault {
        try {
            return action.get();
        } catch (ParkSmartException e) {
            throw new ReservationFault(e.getMessage(), new ReservationFaultInfo(e.getCode(), e.getMessage(), e.getDetails()));
        } catch (RuntimeException e) {
            LOG.log(Level.SEVERE, "Erreur interne SOAP", e);
            throw new ReservationFault("Erreur interne du service",
                    new ReservationFaultInfo("INTERNAL_ERROR", "Erreur interne du service : " + e.getMessage(), List.of()));
        }
    }
}
