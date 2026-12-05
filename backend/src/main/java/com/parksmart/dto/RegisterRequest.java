package com.parksmart.dto;

/** Inscription publique : crée toujours un compte DRIVER. */
public record RegisterRequest(String fullName, String email, String phone, String password) {
}
