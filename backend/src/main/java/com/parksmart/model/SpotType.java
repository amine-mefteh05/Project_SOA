package com.parksmart.model;

import java.math.BigDecimal;

/**
 * Type de place et coefficient tarifaire appliqué au tarif horaire du parking.
 * Exemple : une place ELECTRIQUE coûte 25 % de plus (borne de recharge),
 * une place PMR bénéficie d'une réduction de 50 %.
 */
public enum SpotType {
    STANDARD("Standard", "1.00"),
    COMPACT("Compacte", "0.80"),
    ELECTRIQUE("Électrique (borne)", "1.25"),
    PMR("PMR (mobilité réduite)", "0.50");

    private final String label;
    private final BigDecimal multiplier;

    SpotType(String label, String multiplier) {
        this.label = label;
        this.multiplier = new BigDecimal(multiplier);
    }

    public String getLabel() {
        return label;
    }

    public BigDecimal getMultiplier() {
        return multiplier;
    }
}
