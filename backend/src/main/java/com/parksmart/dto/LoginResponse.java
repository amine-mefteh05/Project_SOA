package com.parksmart.dto;

import java.time.LocalDateTime;

/** Jeton à envoyer ensuite dans l'en-tête HTTP « Authorization: Bearer &lt;token&gt; ». */
public record LoginResponse(String token, LocalDateTime expiresAt, UserDto user) {
}
