package com.parksmart.ui.util;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/** Créneaux horaires de 30 minutes pour les listes déroulantes. */
public final class TimeSlots {

    private TimeSlots() {
    }

    public static List<String> all() {
        List<String> l = new ArrayList<>();
        for (int h = 0; h < 24; h++) {
            l.add(String.format("%02d:00", h));
            l.add(String.format("%02d:30", h));
        }
        return l;
    }

    /** Prochain créneau (heure pleine suivante). */
    public static LocalDateTime nextSlot() {
        return LocalDateTime.now().plusHours(1).withMinute(0).withSecond(0).withNano(0);
    }

    public static String format(LocalDateTime d) {
        return String.format("%02d:%02d", d.getHour(), d.getMinute() >= 30 ? 30 : 0);
    }

    public static LocalDateTime combine(java.time.LocalDate date, String slot) {
        return LocalDateTime.of(date, LocalTime.parse(slot == null ? "09:00" : slot));
    }
}
