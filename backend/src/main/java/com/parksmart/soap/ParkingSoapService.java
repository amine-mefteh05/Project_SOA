package com.parksmart.soap;

import com.parksmart.soap.types.PriceQuote;
import com.parksmart.soap.types.ReservationRequest;
import com.parksmart.soap.types.TicketInfo;
import com.parksmart.soap.types.ValidationResult;
import jakarta.jws.WebMethod;
import jakarta.jws.WebParam;
import jakarta.jws.WebResult;
import jakarta.jws.WebService;
import jakarta.jws.soap.SOAPBinding;

/**
 * CONTRAT du service SOAP (Service Endpoint Interface).
 * <p>
 * Cette interface est la source du WSDL généré automatiquement par JAX-WS :
 * chaque {@code @WebMethod} devient une opération du portType, chaque {@code @WebParam}
 * un élément du message d'entrée, et {@link ReservationFault} un élément {@code <fault>}.
 * Style document/literal (recommandation WS-I Basic Profile).
 */
@WebService(name = "ParkingSoapService", targetNamespace = SoapNamespaces.NS)
@SOAPBinding(style = SOAPBinding.Style.DOCUMENT, use = SOAPBinding.Use.LITERAL)
public interface ParkingSoapService {

    /**
     * Vérifie qu'une demande de réservation est valide (données + règles métier : place en service,
     * parking ouvert, pas de chevauchement) SANS l'enregistrer.
     *
     @WebResult	Définit le résultat XML
     */
    @WebMethod(operationName = "validateReservation")
    @WebResult(name = "validationResult")
    ValidationResult validateReservation(
            @WebParam(name = "reservationRequest") ReservationRequest request) throws ReservationFault;

    /** Calcule le prix d'une réservation selon le parking, la durée et le type de place. */
    @WebMethod(operationName = "calculatePrice")
    @WebResult(name = "priceQuote")
    PriceQuote calculatePrice(
            @WebParam(name = "parkingId") long parkingId,
            @WebParam(name = "durationHours") int durationHours,
            @WebParam(name = "spotType") String spotType) throws ReservationFault;

    /** Génère (ou renvoie s'il existe déjà) le ticket d'une réservation confirmée, avec son QR Code. */
    @WebMethod(operationName = "generateTicket")
    @WebResult(name = "ticket")
    TicketInfo generateTicket(
            @WebParam(name = "reservationId") long reservationId) throws ReservationFault;
}
