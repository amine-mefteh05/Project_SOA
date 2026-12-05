package com.parksmart.soap;

import com.parksmart.soap.types.ReservationFaultInfo;
import jakarta.xml.ws.WebFault;

/**
 * SOAP Fault personnalisé. Lorsqu'il est levé, JAX-WS renvoie un message
 * {@code <soap:Fault>} dont l'élément {@code <detail>} contient un {@link ReservationFaultInfo}
 * (code fonctionnel + message + détails). Côté client, wsimport régénère cette exception typée.
 */
@WebFault(name = "ReservationFault", targetNamespace = SoapNamespaces.NS)
public class ReservationFault extends Exception {

    private final ReservationFaultInfo faultInfo;

    public ReservationFault(String message, ReservationFaultInfo faultInfo) {
        super(message);
        this.faultInfo = faultInfo;
    }

    public ReservationFault(String message, ReservationFaultInfo faultInfo, Throwable cause) {
        super(message, cause);
        this.faultInfo = faultInfo;
    }

    /** Méthode exigée par JAX-WS pour sérialiser le détail du fault. */
    public ReservationFaultInfo getFaultInfo() {
        return faultInfo;
    }
}
