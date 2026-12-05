package com.parksmart.xml;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlAttribute;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlType;
import jakarta.xml.bind.annotation.XmlValue;
import jakarta.xml.bind.annotation.adapters.XmlJavaTypeAdapter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Élément {@code <reservation>} du fichier XML (mapping JAXB conforme à reservation.xsd). */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "ReservationType",
        propOrder = {"clientId", "parkingId", "placeId", "vehicule", "dateDebut", "duree", "prix", "statut"})
public class XmlReservation {

    @XmlAttribute(required = true)
    private String id;
    @XmlElement(required = true)
    private String clientId;
    @XmlElement(required = true)
    private String parkingId;
    @XmlElement(required = true)
    private String placeId;
    private String vehicule;
    @XmlElement(required = true)
    @XmlJavaTypeAdapter(LocalDateTimeAdapter.class)
    private LocalDateTime dateDebut;
    private int duree;
    @XmlElement(required = true)
    private Prix prix;
    @XmlElement(required = true)
    private String statut;

    /** {@code <prix devise="TND">5.00</prix>} : valeur + attribut. */
    @XmlAccessorType(XmlAccessType.FIELD)
    public static class Prix {
        @XmlValue
        private BigDecimal montant;
        @XmlAttribute
        private String devise;

        public Prix() {
        }

        public Prix(BigDecimal montant, String devise) {
            this.montant = montant;
            this.devise = devise;
        }

        public BigDecimal getMontant() { return montant; }
        public String getDevise() { return devise == null ? "TND" : devise; }
    }

    public XmlReservation() {
    }

    public XmlReservation(String id, String clientId, String parkingId, String placeId, String vehicule,
                          LocalDateTime dateDebut, int duree, BigDecimal prix, String statut) {
        this.id = id;
        this.clientId = clientId;
        this.parkingId = parkingId;
        this.placeId = placeId;
        this.vehicule = vehicule;
        this.dateDebut = dateDebut;
        this.duree = duree;
        this.prix = new Prix(prix, "TND");
        this.statut = statut;
    }

    public String getId() { return id; }
    public String getClientId() { return clientId; }
    public String getParkingId() { return parkingId; }
    public String getPlaceId() { return placeId; }
    public String getVehicule() { return vehicule; }
    public LocalDateTime getDateDebut() { return dateDebut; }
    public int getDuree() { return duree; }
    public BigDecimal getPrix() { return prix == null ? null : prix.getMontant(); }
    public String getDevise() { return prix == null ? "TND" : prix.getDevise(); }
    public String getStatut() { return statut; }

    @Override
    public String toString() {
        return String.format("%-7s | %-6s | %-7s | %-6s | %-19s | %3d h | %7s %s | %s",
                id, clientId, parkingId, placeId, dateDebut, duree, getPrix(), getDevise(), statut);
    }
}
