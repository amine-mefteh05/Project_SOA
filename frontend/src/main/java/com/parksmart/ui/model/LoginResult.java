package com.parksmart.ui.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.LocalDateTime;

@JsonIgnoreProperties(ignoreUnknown = true)
public record LoginResult(String token, LocalDateTime expiresAt, UserInfo user) {
}
