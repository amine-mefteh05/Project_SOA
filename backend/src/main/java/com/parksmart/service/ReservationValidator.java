package com.parksmart.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Validation des données d'une demande de réservation (indépendante de la base de données).
 * Utilisée à la fois par l'API REST (création) et par le service SOAP validateReservation.
 */
public class ReservationValidator {

    /** Tolérance pour une réservation « immédiate » saisie quelques minutes avant. */
    public static final int PAST_TOLERANCE_MINUTES = 15;
    public static final int MAX_DAYS_IN_ADVANCE = 60;
    private static final Pattern PLATE = Pattern.compile("^[A-Za-z0-9 -]{4,15}$");

    public List<String> validate(Long spotId, LocalDateTime start, Integer durationHours, String plate,
                                 LocalDateTime now) {
        List<String> errors = new ArrayList<>();
        if (spotId == null) errors.add("La place (spotId) est obligatoire.");
        if (start == null) {
            errors.add("La date de début est obligatoire.");
        } else {
            if (start.isBefore(now.minusMinutes(PAST_TOLERANCE_MINUTES))) {
                errors.add("La date de début ne peut pas être dans le passé.");
            }
            if (start.isAfter(now.plusDays(MAX_DAYS_IN_ADVANCE))) {
                errors.add("Une réservation ne peut pas être faite plus de " + MAX_DAYS_IN_ADVANCE + " jours à l'avance.");
            }
        }
        if (durationHours == null) {
            errors.add("La durée est obligatoire.");
        } else if (durationHours < PricingService.MIN_DURATION || durationHours > PricingService.MAX_DURATION) {
            errors.add("La durée doit être comprise entre " + PricingService.MIN_DURATION + " et "
                    + PricingService.MAX_DURATION + " heures.");
        }
        if (plate != null && !plate.isBlank() && !PLATE.matcher(plate.trim()).matches()) {
            errors.add("Immatriculation invalide (4 à 15 caractères alphanumériques, ex. 123 TU 4567).");
        }
        return errors;
    }
}
