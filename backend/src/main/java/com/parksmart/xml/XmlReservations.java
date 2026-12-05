package com.parksmart.xml;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlAttribute;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlRootElement;
import jakarta.xml.bind.annotation.adapters.XmlJavaTypeAdapter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Élément racine {@code <reservations>} (JAXB). */
@XmlRootElement(name = "reservations")
@XmlAccessorType(XmlAccessType.FIELD)
public class XmlReservations {

    @XmlAttribute
    private String source;

    @XmlAttribute
    @XmlJavaTypeAdapter(LocalDateTimeAdapter.class)
    private LocalDateTime generatedAt;

    @XmlElement(name = "reservation")
    private List<XmlReservation> reservations = new ArrayList<>();

    public XmlReservations() {
    }

    public XmlReservations(String source, LocalDateTime generatedAt, List<XmlReservation> reservations) {
        this.source = source;
        this.generatedAt = generatedAt;
        this.reservations = new ArrayList<>(reservations);
    }

    public String getSource() { return source; }
    public LocalDateTime getGeneratedAt() { return generatedAt; }
    public List<XmlReservation> getReservations() { return reservations; }
}
