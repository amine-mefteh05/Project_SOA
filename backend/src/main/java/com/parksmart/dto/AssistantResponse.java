package com.parksmart.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Réponse de l'assistant intelligent.
 * <ul>
 *   <li>{@code mode} = GEMINI ou FALLBACK (règles simples) ;</li>
 *   <li>{@code recommendations} provient TOUJOURS de la base de données (jamais du modèle d'IA) ;</li>
 *   <li>{@code answer} est le texte explicatif (rédigé par Gemini ou par un gabarit).</li>
 * </ul>
 */
public record AssistantResponse(String mode, boolean aiAvailable, String notice, Criteria criteria,
                                List<Recommendation> recommendations, String answer) {

    /** Critères extraits de la demande en langage naturel. */
    public record Criteria(String city, String zone, Integer durationHours, BigDecimal maxBudget, String spotType,
                           Boolean covered, Boolean evCharging, boolean preferCheapest, LocalDateTime startTime) {
    }

    public record Recommendation(Long parkingId, String name, String address, String city, String zone,
                                 int freeSpots, BigDecimal hourlyRate, BigDecimal estimatedPrice,
                                 int durationHours, boolean covered, boolean evCharging, List<String> reasons) {
    }
}
