package com.parksmart.soap.types;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlType;

import java.util.ArrayList;
import java.util.List;

/** Contenu de l'élément {@code <detail>} du SOAP Fault (fault bean JAXB). */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "reservationFaultInfo", propOrder = {"code", "message", "details"})
public class ReservationFaultInfo {

    private String code;
    private String message;
    @XmlElement(name = "detail")
    private List<String> details = new ArrayList<>();

    public ReservationFaultInfo() {
    }

    public ReservationFaultInfo(String code, String message, List<String> details) {
        this.code = code;
        this.message = message;
        this.details = details == null ? new ArrayList<>() : new ArrayList<>(details);
    }

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    public List<String> getDetails() { return details; }
    public void setDetails(List<String> details) { this.details = details; }
}
