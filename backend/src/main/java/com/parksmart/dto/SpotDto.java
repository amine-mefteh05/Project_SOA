package com.parksmart.dto;

import java.math.BigDecimal;

/**
 * Place de parking. {@code available} vaut null si aucune période n'a été demandée,
 * sinon true/false selon les réservations confirmées sur la période.
 */
public record SpotDto(Long id, String code, Long parkingId, String parkingName, int level, String type,
                      String typeLabel, BigDecimal priceMultiplier, String status, Boolean available) {
}
