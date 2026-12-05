package com.parksmart.ai;

import com.parksmart.dto.AssistantResponse.Criteria;

import java.math.BigDecimal;
import java.text.Normalizer;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Mode de secours de l'assistant : extraction des critères par règles simples
 * (expressions régulières + mots-clés), sans aucun service externe.
 */
public class RuleBasedCriteriaExtractor {

    private static final Map<String, Integer> NUMBER_WORDS = new LinkedHashMap<>();
    private static final Map<String, String> ZONE_SYNONYMS = new LinkedHashMap<>();

    static {
        String[] words = {"une", "deux", "trois", "quatre", "cinq", "six", "sept", "huit", "neuf", "dix", "onze", "douze"};
        for (int i = 0; i < words.length; i++) NUMBER_WORDS.put(words[i], i + 1);
        NUMBER_WORDS.put("un", 1);
        NUMBER_WORDS.put("vingt-quatre", 24);
        ZONE_SYNONYMS.put("centre ville", "centre-ville");
        ZONE_SYNONYMS.put("centre-ville", "centre-ville");
        ZONE_SYNONYMS.put("centre de sfax", "centre-ville");
        ZONE_SYNONYMS.put("bab bhar", "centre-ville");
        ZONE_SYNONYMS.put("gare", "centre-ville");
        ZONE_SYNONYMS.put("medina", "medina");
        ZONE_SYNONYMS.put("souk", "medina");
        ZONE_SYNONYMS.put("bab diwan", "medina");
        ZONE_SYNONYMS.put("faculte", "universite");
        ZONE_SYNONYMS.put("fac ", "universite");
        ZONE_SYNONYMS.put("universite", "universite");
        ZONE_SYNONYMS.put("campus", "universite");
        ZONE_SYNONYMS.put("aeroport", "aeroport");
        ZONE_SYNONYMS.put("avion", "aeroport");
        ZONE_SYNONYMS.put("port", "port");
        ZONE_SYNONYMS.put("ferry", "port");
        ZONE_SYNONYMS.put("kerkennah", "port");
        ZONE_SYNONYMS.put("el jadida", "sfax el jadida");
        ZONE_SYNONYMS.put("centre urbain nord", "centre urbain nord");
    }

    private static final Pattern DURATION_NUM =
            Pattern.compile("(?<!a |vers |a partir de )\\b(\\d{1,2})\\s*(h\\b|heures?\\b|hrs?\\b)");
    private static final Pattern DURATION_WORD =
            Pattern.compile("\\b(" + String.join("|", NUMBER_WORDS.keySet()) + ")\\s+heures?\\b");
    private static final Pattern BUDGET =
            Pattern.compile("(\\d+(?:[.,]\\d{1,3})?)\\s*(dt|dinars?|tnd|d\\b)");
    private static final Pattern START_HOUR = Pattern.compile("\\b(?:a|vers|des|a partir de)\\s+(\\d{1,2})\\s*h(\\d{2})?");

    /**
     * @param knownZones  zones existantes en base (le résultat est toujours une zone réelle ou null)
     * @param knownCities villes existantes en base
     */
    public Criteria extract(String message, List<String> knownZones, List<String> knownCities, LocalDateTime now) {
        String text = " " + normalize(message) + " ";

        Integer duration = null;
        Matcher m = DURATION_NUM.matcher(text);
        if (m.find()) duration = Integer.parseInt(m.group(1));
        if (duration == null) {
            Matcher w = DURATION_WORD.matcher(text);
            if (w.find()) duration = NUMBER_WORDS.get(w.group(1));
        }
        if (duration == null) {
            if (text.contains("demi-journee") || text.contains("demi journee")) duration = 4;
            else if (text.contains("week-end") || text.contains("weekend")) duration = 48;
            else if (text.contains("journee") || text.contains("toute la journee")) duration = 8;
            else if (text.contains("nuit")) duration = 12;
        }
        if (duration != null) duration = Math.max(1, Math.min(72, duration));

        BigDecimal budget = null;
        Matcher b = BUDGET.matcher(text);
        if (b.find()) budget = new BigDecimal(b.group(1).replace(',', '.'));

        boolean cheapest = budget != null || containsAny(text, "budget", "pas cher", "moins cher", "economique",
                "petit prix", "bon marche", "abordable", "le moins");

        String zone = matchZone(text, knownZones);
        String city = null;
        for (String c : knownCities) {
            if (text.contains(" " + normalize(c) + " ") || text.contains(normalize(c))) {
                city = c;
                break;
            }
        }

        String spotType = null;
        Boolean ev = null;
        if (containsAny(text, "electrique", "recharge", "borne", "tesla")) {
            spotType = "ELECTRIQUE";
            ev = true;
        } else if (containsAny(text, "handicap", "pmr", "mobilite reduite", "fauteuil")) {
            spotType = "PMR";
        }
        Boolean covered = containsAny(text, "couvert", "souterrain", "a l'abri", "abrite", "pluie", "ombre") ? true : null;

        LocalDateTime start = null;
        LocalDate day = text.contains("apres-demain") || text.contains("apres demain") ? now.toLocalDate().plusDays(2)
                : text.contains("demain") ? now.toLocalDate().plusDays(1) : null;
        Matcher h = START_HOUR.matcher(text);
        if (h.find()) {
            int hour = Integer.parseInt(h.group(1));
            int minute = h.group(2) == null ? 0 : Integer.parseInt(h.group(2));
            if (hour < 24 && minute < 60) {
                LocalDate d = day != null ? day : now.toLocalDate();
                start = LocalDateTime.of(d, LocalTime.of(hour, minute));
                if (start.isBefore(now)) start = start.plusDays(1);
            }
        } else if (day != null) {
            start = LocalDateTime.of(day, LocalTime.of(9, 0));
        } else if (text.contains("ce soir")) {
            start = LocalDateTime.of(now.toLocalDate(), LocalTime.of(19, 0));
        }

        return new Criteria(city, zone, duration, budget, spotType, covered, ev, cheapest, start);
    }

    private static String matchZone(String text, List<String> knownZones) {
        for (String z : knownZones) {
            if (text.contains(normalize(z))) return z;
        }
        for (Map.Entry<String, String> e : ZONE_SYNONYMS.entrySet()) {
            if (text.contains(e.getKey())) {
                for (String z : knownZones) {
                    if (normalize(z).equals(e.getValue())) return z;
                }
            }
        }
        return null;
    }

    private static boolean containsAny(String text, String... keys) {
        for (String k : keys) if (text.contains(k)) return true;
        return false;
    }

    /** Minuscules + suppression des accents : « Médina » → « medina ». */
    public static String normalize(String s) {
        if (s == null) return "";
        String n = Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return n.toLowerCase(Locale.ROOT).replace('’', '\'').replaceAll("\\s+", " ").trim();
    }
}
