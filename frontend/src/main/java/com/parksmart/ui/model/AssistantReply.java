package com.parksmart.ui.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record AssistantReply(String mode, boolean aiAvailable, String notice, Criteria criteria,
                             List<Recommendation> recommendations, String answer) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Criteria(String city, String zone, Integer durationHours, BigDecimal maxBudget, String spotType,
                           Boolean covered, Boolean evCharging, boolean preferCheapest, LocalDateTime startTime) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Recommendation(Long parkingId, String name, String address, String city, String zone,
                                 int freeSpots, BigDecimal hourlyRate, BigDecimal estimatedPrice,
                                 int durationHours, boolean covered, boolean evCharging, List<String> reasons) {
    }
}
