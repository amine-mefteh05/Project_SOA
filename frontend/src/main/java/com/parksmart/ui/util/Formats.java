package com.parksmart.ui.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Mise en forme des montants et des dates pour l'affichage. */
public final class Formats {

    private static final Locale FR = Locale.FRANCE;
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("EEE dd MMM yyyy · HH:mm", FR);
    private static final DateTimeFormatter SHORT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm", FR);
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm", FR);
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("EEE dd MMM", FR);

    private Formats() {
    }

    public static String money(BigDecimal v) {
        if (v == null) return "—";
        return String.format(FR, "%,.2f TND", v.setScale(2, RoundingMode.HALF_UP));
    }

    public static String dateTime(LocalDateTime d) {
        return d == null ? "—" : capitalize(DATE_TIME.format(d));
    }

    public static String shortDateTime(LocalDateTime d) {
        return d == null ? "—" : SHORT.format(d);
    }

    public static String time(LocalDateTime d) {
        return d == null ? "—" : TIME.format(d);
    }

    public static String day(LocalDateTime d) {
        return d == null ? "—" : capitalize(DAY.format(d));
    }

    public static String percent(double v) {
        return String.format(FR, "%.1f %%", v);
    }

    public static String initials(String name) {
        if (name == null || name.isBlank()) return "?";
        String[] parts = name.trim().split("\\s+");
        String s = parts[0].substring(0, 1) + (parts.length > 1 ? parts[parts.length - 1].substring(0, 1) : "");
        return s.toUpperCase(FR);
    }

    public static String statusLabel(String status) {
        if (status == null) return "—";
        return switch (status) {
            case "CONFIRMEE" -> "Confirmée";
            case "ANNULEE" -> "Annulée";
            case "TERMINEE" -> "Terminée";
            case "EN_SERVICE" -> "En service";
            case "HORS_SERVICE" -> "Hors service";
            case "ADMIN" -> "Administrateur";
            case "DRIVER" -> "Conducteur";
            default -> status;
        };
    }

    private static String capitalize(String s) {
        return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }
}
