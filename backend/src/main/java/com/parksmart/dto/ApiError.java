package com.parksmart.dto;

import java.time.LocalDateTime;
import java.util.List;

/** Format JSON unique de toutes les erreurs de l'API REST. */
public record ApiError(int status, String code, String message, List<String> details, String path,
                       LocalDateTime timestamp) {
}
