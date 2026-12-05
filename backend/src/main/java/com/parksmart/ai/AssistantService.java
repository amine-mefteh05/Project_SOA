package com.parksmart.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.parksmart.dto.AssistantResponse;
import com.parksmart.dto.AssistantResponse.Criteria;
import com.parksmart.dto.AssistantResponse.Recommendation;
import com.parksmart.dto.ParkingAvailabilityDto;
import com.parksmart.dto.ParkingDto;
import com.parksmart.exception.BusinessValidationException;
import com.parksmart.service.ParkingService;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

/**
 * Assistant intelligent de recherche de parking.
 * <ol>
 *   <li>Compréhension : extraction des critères (Gemini si disponible, sinon règles) ;</li>
 *   <li>Données : recherche des parkings RÉELLEMENT disponibles via {@link ParkingService} (MySQL) ;</li>
 *   <li>Explication : texte rédigé par Gemini à partir de ces seules données, vérifié par {@link AnswerGuard},
 *       sinon texte généré par gabarit.</li>
 * </ol>
 * Gemini ne produit donc jamais la liste des parkings, les prix ou les disponibilités.
 */
public class AssistantService {

    private static final Logger LOG = Logger.getLogger(AssistantService.class.getName());
    private static final int MAX_RESULTS = 3;
    private static final int DEFAULT_DURATION = 2;

    private final ParkingService parkingService;
    private final GeminiClient gemini;
    private final RuleBasedCriteriaExtractor rules = new RuleBasedCriteriaExtractor();
    private final ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

    public AssistantService(ParkingService parkingService, GeminiClient gemini) {
        this.parkingService = parkingService;
        this.gemini = gemini;
    }

    public Map<String, Object> status() {
        Map<String, Object> s = new LinkedHashMap<>();
        s.put("geminiConfigured", gemini.isConfigured());
        s.put("model", gemini.isConfigured() ? gemini.getModel() : null);
        s.put("mode", gemini.isConfigured() ? "GEMINI" : "FALLBACK");
        s.put("message", gemini.isConfigured() ? "Assistant Gemini actif"
                : "Mode intelligent externe indisponible (GEMINI_API_KEY absente) : assistant à base de règles.");
        return s;
    }

    public AssistantResponse ask(String message) {
        if (message == null || message.isBlank()) {
            throw new BusinessValidationException("Le message de l'assistant est vide.");
        }
        if (message.length() > 1000) {
            throw new BusinessValidationException("Le message ne doit pas dépasser 1000 caractères.");
        }
        LocalDateTime now = LocalDateTime.now();
        Map<String, List<String>> filters = parkingService.filters();
        List<String> zones = filters.get("zones");
        List<String> cities = filters.get("cities");

        // 1. Compréhension de la demande
        Criteria criteria = rules.extract(message, zones, cities, now);
        String mode = "FALLBACK";
        String notice = null;
        if (gemini.isConfigured()) {
            try {
                criteria = merge(criteria, extractWithGemini(message, zones, cities, now), zones, cities);
                mode = "GEMINI";
            } catch (Exception e) {
                LOG.warning("Gemini indisponible, bascule sur les règles : " + e.getMessage());
                notice = "Le service Gemini n'a pas répondu (" + e.getMessage() + ") : analyse par règles utilisée.";
            }
        } else {
            notice = "Mode intelligent externe indisponible (clé GEMINI_API_KEY absente) : assistant à base de règles.";
        }

        // 2. Recherche dans les données réelles
        List<String> globalNotes = new ArrayList<>();
        List<Recommendation> recos = recommend(criteria, now, globalNotes);

        // 3. Explication
        String answer = templateAnswer(criteria, recos, globalNotes);
        if ("GEMINI".equals(mode) && !recos.isEmpty()) {
            try {
                String aiText = explainWithGemini(message, criteria, recos, globalNotes);
                if (AnswerGuard.isGrounded(aiText, recos, criteria.maxBudget())) {
                    answer = aiText.replace("**", "").replace("__", "").trim(); // texte brut (pas de Markdown)
                } else {
                    notice = "La réponse de Gemini contenait des montants non vérifiables : explication standard affichée.";
                }
            } catch (GeminiException e) {
                notice = "Gemini n'a pas pu rédiger l'explication (" + e.getMessage() + ").";
            }
        }
        return new AssistantResponse(mode, gemini.isConfigured(), notice, criteria, recos, answer);
    }

    // ------------------------------------------------------------------ Recherche (données réelles)

    List<Recommendation> recommend(Criteria c, LocalDateTime now, List<String> notes) {
        int duration = c.durationHours() == null ? DEFAULT_DURATION : c.durationHours();
        LocalDateTime start = c.startTime() == null || c.startTime().isBefore(now) ? now : c.startTime();

        List<ParkingAvailabilityDto> found = parkingService.searchAvailable(c.city(), c.zone(), null, start, duration,
                c.spotType(), null);
        if (found.isEmpty() && c.zone() != null) {
            notes.add("Aucune place libre dans la zone « " + c.zone() + " » : recherche élargie à toute la ville.");
            found = parkingService.searchAvailable(c.city(), null, null, start, duration, c.spotType(), null);
        }
        if (Boolean.TRUE.equals(c.covered())) {
            List<ParkingAvailabilityDto> coveredOnly = found.stream().filter(a -> a.parking().covered()).toList();
            if (coveredOnly.isEmpty()) notes.add("Aucun parking couvert disponible : parkings non couverts proposés.");
            else found = coveredOnly;
        }
        if (Boolean.TRUE.equals(c.evCharging())) {
            List<ParkingAvailabilityDto> ev = found.stream().filter(a -> a.parking().evCharging()).toList();
            if (!ev.isEmpty()) found = ev;
        }
        if (c.maxBudget() != null) {
            List<ParkingAvailabilityDto> inBudget = found.stream()
                    .filter(a -> a.estimatedPrice().compareTo(c.maxBudget()) <= 0).toList();
            if (inBudget.isEmpty() && !found.isEmpty()) {
                notes.add("Aucun parking ne respecte le budget de " + c.maxBudget() + " TND : voici les moins chers.");
            } else {
                found = inBudget;
            }
        }

        Comparator<ParkingAvailabilityDto> order = c.preferCheapest()
                ? Comparator.comparing(ParkingAvailabilityDto::estimatedPrice).thenComparing(a -> -a.freeSpots())
                : Comparator.comparing((ParkingAvailabilityDto a) -> -a.freeSpots())
                .thenComparing(ParkingAvailabilityDto::estimatedPrice);
        List<ParkingAvailabilityDto> sorted = found.stream().sorted(order).limit(MAX_RESULTS).toList();
        BigDecimal minPrice = sorted.stream().map(ParkingAvailabilityDto::estimatedPrice).min(BigDecimal::compareTo)
                .orElse(null);

        List<Recommendation> result = new ArrayList<>();
        for (ParkingAvailabilityDto a : sorted) {
            ParkingDto p = a.parking();
            List<String> reasons = new ArrayList<>();
            reasons.add(a.freeSpots() + " place(s) libre(s) sur la période demandée");
            reasons.add("Prix estimé " + a.estimatedPrice() + " TND pour " + duration + " h (tarif " + p.hourlyRate()
                    + " TND/h)");
            if (c.zone() != null && c.zone().equalsIgnoreCase(p.zone())) reasons.add("Situé dans la zone " + p.zone());
            if (p.covered()) reasons.add("Parking couvert");
            if (p.evCharging()) reasons.add("Bornes de recharge électrique");
            if (minPrice != null && a.estimatedPrice().compareTo(minPrice) == 0 && sorted.size() > 1) {
                reasons.add("Option la moins chère");
            }
            result.add(new Recommendation(p.id(), p.name(), p.address(), p.city(), p.zone(), a.freeSpots(),
                    p.hourlyRate(), a.estimatedPrice(), duration, p.covered(), p.evCharging(), reasons));
        }
        return result;
    }

    // ------------------------------------------------------------------ Gemini

    private Criteria extractWithGemini(String message, List<String> zones, List<String> cities, LocalDateTime now)
            throws GeminiException {
        String system = """
                Tu extrais des critères de recherche de parking à partir d'une demande en français.
                Réponds UNIQUEMENT avec un objet JSON ayant exactement ces clés :
                {"city": string|null, "zone": string|null, "durationHours": integer|null, "maxBudget": number|null,
                 "spotType": "STANDARD"|"COMPACT"|"ELECTRIQUE"|"PMR"|null, "covered": boolean|null,
                 "evCharging": boolean|null, "preferCheapest": boolean, "startTime": "yyyy-MM-ddTHH:mm:ss"|null}
                Règles : n'invente aucune valeur ; "zone" doit être choisie dans la liste fournie ou null ;
                "city" doit être choisie dans la liste fournie ou null ; un budget limité => preferCheapest = true.
                """;
        String prompt = "Date et heure actuelles : " + now.withNano(0) + "\nZones connues : " + zones
                + "\nVilles connues : " + cities + "\nDemande : " + message;
        String json = gemini.generate(system, prompt, true);
        try {
            JsonNode n = mapper.readTree(stripFences(json));
            LocalDateTime start = null;
            if (n.hasNonNull("startTime")) {
                try {
                    start = LocalDateTime.parse(n.get("startTime").asText());
                } catch (Exception ignored) {
                    start = null;
                }
            }
            return new Criteria(text(n, "city"), text(n, "zone"),
                    n.hasNonNull("durationHours") ? n.get("durationHours").asInt() : null,
                    n.hasNonNull("maxBudget") ? new BigDecimal(n.get("maxBudget").asText()) : null,
                    text(n, "spotType"),
                    n.hasNonNull("covered") ? n.get("covered").asBoolean() : null,
                    n.hasNonNull("evCharging") ? n.get("evCharging").asBoolean() : null,
                    n.path("preferCheapest").asBoolean(false), start);
        } catch (Exception e) {
            throw new GeminiException("JSON Gemini illisible", e);
        }
    }

    private String explainWithGemini(String message, Criteria c, List<Recommendation> recos, List<String> notes)
            throws GeminiException {
        String system = """
                Tu es l'assistant de l'application ParkSmart AI. Rédige en français une réponse courte (4 phrases maximum)
                qui recommande les parkings fournis dans les DONNÉES, dans le même ordre.
                Interdictions : n'invente aucun parking, aucun prix, aucune disponibilité, aucune adresse.
                Utilise uniquement les noms, prix (TND) et nombres de places présents dans les DONNÉES.
                """;
        try {
            String data = mapper.writeValueAsString(Map.of("criteres", c, "recommandations", recos, "remarques", notes));
            return gemini.generate(system, "Demande : " + message + "\nDONNÉES : " + data, false);
        } catch (com.fasterxml.jackson.core.JsonProcessingException e) {
            throw new GeminiException("Sérialisation impossible", e);
        }
    }

    /** Les valeurs Gemini priment, mais seulement si elles sont cohérentes avec la base (zones/villes réelles). */
    static Criteria merge(Criteria rules, Criteria ai, List<String> zones, List<String> cities) {
        String zone = ai.zone() != null && zones.stream().anyMatch(z -> z.equalsIgnoreCase(ai.zone())) ? ai.zone() : rules.zone();
        String city = ai.city() != null && cities.stream().anyMatch(x -> x.equalsIgnoreCase(ai.city())) ? ai.city() : rules.city();
        Integer duration = ai.durationHours() != null && ai.durationHours() >= 1 && ai.durationHours() <= 72
                ? ai.durationHours() : rules.durationHours();
        String type = ai.spotType() != null && List.of("STANDARD", "COMPACT", "ELECTRIQUE", "PMR").contains(ai.spotType())
                && !"STANDARD".equals(ai.spotType()) ? ai.spotType() : rules.spotType();
        BigDecimal budget = ai.maxBudget() != null && ai.maxBudget().signum() > 0 ? ai.maxBudget() : rules.maxBudget();
        return new Criteria(city, zone, duration, budget, type,
                ai.covered() != null ? ai.covered() : rules.covered(),
                ai.evCharging() != null ? ai.evCharging() : rules.evCharging(),
                ai.preferCheapest() || rules.preferCheapest(),
                ai.startTime() != null ? ai.startTime() : rules.startTime());
    }

    // ------------------------------------------------------------------ Gabarit (mode secours)

    static String templateAnswer(Criteria c, List<Recommendation> recos, List<String> notes) {
        StringBuilder sb = new StringBuilder();
        List<String> understood = new ArrayList<>();
        if (c.zone() != null) understood.add("zone " + c.zone());
        if (c.city() != null) understood.add("ville " + c.city());
        understood.add((c.durationHours() == null ? DEFAULT_DURATION + " h (par défaut)" : c.durationHours() + " h"));
        if (c.maxBudget() != null) understood.add("budget max " + c.maxBudget() + " TND");
        else if (c.preferCheapest()) understood.add("budget limité");
        if (c.spotType() != null) understood.add("place " + c.spotType());
        if (Boolean.TRUE.equals(c.covered())) understood.add("parking couvert");
        if (c.startTime() != null) understood.add("à partir du " + c.startTime().toString().replace('T', ' '));
        sb.append("J'ai compris : ").append(String.join(", ", understood)).append(".\n");
        notes.forEach(n -> sb.append(n).append("\n"));
        if (recos.isEmpty()) {
            sb.append("Désolé, aucun parking n'a de place libre correspondant à ces critères pour le moment.");
            return sb.toString().trim();
        }
        Recommendation best = recos.get(0);
        sb.append("Je vous recommande « ").append(best.name()).append(" » (").append(best.zone()).append(") : ")
                .append(best.freeSpots()).append(" place(s) libre(s), environ ").append(best.estimatedPrice())
                .append(" TND pour ").append(best.durationHours()).append(" h.");
        if (recos.size() > 1) {
            sb.append(" Autres options : ");
            List<String> others = new ArrayList<>();
            for (int i = 1; i < recos.size(); i++) {
                Recommendation r = recos.get(i);
                others.add(r.name() + " (" + r.estimatedPrice() + " TND)");
            }
            sb.append(String.join(", ", others)).append('.');
        }
        return sb.toString().trim();
    }

    private static String text(JsonNode n, String field) {
        return n.hasNonNull(field) && !n.get(field).asText().isBlank() ? n.get(field).asText() : null;
    }

    private static String stripFences(String s) {
        String t = s.trim();
        if (t.startsWith("```")) {
            t = t.replaceFirst("^```(json)?", "").replaceFirst("```$", "").trim();
        }
        return t;
    }
}
