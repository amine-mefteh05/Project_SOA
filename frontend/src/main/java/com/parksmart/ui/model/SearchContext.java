package com.parksmart.ui.model;

import java.time.LocalDateTime;

/** Paramètres transmis de la recherche (ou de l'assistant) vers l'écran de détails d'un parking. */
public record SearchContext(long parkingId, LocalDateTime start, int durationHours, String spotType) {
}
