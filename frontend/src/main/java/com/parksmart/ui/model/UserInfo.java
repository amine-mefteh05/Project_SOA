package com.parksmart.ui.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.LocalDateTime;

@JsonIgnoreProperties(ignoreUnknown = true)
public record UserInfo(Long id, String fullName, String email, String phone, String role, boolean active,
                       LocalDateTime createdAt, long reservationCount) {
    public boolean isAdmin() {
        return "ADMIN".equals(role);
    }
}
