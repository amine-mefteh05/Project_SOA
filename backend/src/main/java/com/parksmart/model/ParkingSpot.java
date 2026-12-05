package com.parksmart.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Place de stationnement (table PARKING_SPOT). Le code est unique à l'intérieur d'un parking. */
@Entity
@Table(name = "parking_spot",
        uniqueConstraints = @UniqueConstraint(name = "uk_spot_parking_code", columnNames = {"parking_id", "code"}))
public class ParkingSpot {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Libellé de la place, ex. A-01. */
    @Column(nullable = false, length = 10)
    private String code;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "parking_id", nullable = false)
    private Parking parking;

    /** Niveau : 0 = rez-de-chaussée, -1 = sous-sol... */
    @Column(name = "floor_level", nullable = false)
    private int level;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 15)
    private SpotType type = SpotType.STANDARD;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 15)
    private SpotStatus status = SpotStatus.EN_SERVICE;

    public ParkingSpot() {
    }

    public ParkingSpot(String code, int level, SpotType type) {
        this.code = code;
        this.level = level;
        this.type = type;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public Parking getParking() { return parking; }
    public void setParking(Parking parking) { this.parking = parking; }
    public int getLevel() { return level; }
    public void setLevel(int level) { this.level = level; }
    public SpotType getType() { return type; }
    public void setType(SpotType type) { this.type = type; }
    public SpotStatus getStatus() { return status; }
    public void setStatus(SpotStatus status) { this.status = status; }
}
