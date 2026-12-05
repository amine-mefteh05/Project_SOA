package com.parksmart.dto;

import java.time.LocalDateTime;

/** Vue publique d'un utilisateur : le hash du mot de passe n'est jamais exposé. */
public record UserDto(Long id, String fullName, String email, String phone, String role, boolean active,
                      LocalDateTime createdAt, long reservationCount) {
}
