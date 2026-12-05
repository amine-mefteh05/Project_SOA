package com.parksmart.ui.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;

@JsonIgnoreProperties(ignoreUnknown = true)
public record Spot(Long id, String code, Long parkingId, String parkingName, int level, String type,
                   String typeLabel, BigDecimal priceMultiplier, String status, Boolean available) {
}
