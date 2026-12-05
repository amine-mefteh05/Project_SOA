package com.parksmart.dto;

import java.math.BigDecimal;

public record ParkingRequest(String code, String name, String address, String city, String zone,
                             Double latitude, Double longitude, BigDecimal hourlyRate, BigDecimal dailyRate,
                             String openingHours, Boolean covered, Boolean evCharging, String description,
                             Boolean active) {
}
