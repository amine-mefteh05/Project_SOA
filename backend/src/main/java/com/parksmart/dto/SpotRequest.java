package com.parksmart.dto;

public record SpotRequest(Long parkingId, String code, Integer level, String type, String status) {
}
