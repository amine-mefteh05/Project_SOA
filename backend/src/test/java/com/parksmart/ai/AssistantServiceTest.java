package com.parksmart.ai;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.parksmart.TestSupport;
import com.parksmart.dto.AssistantResponse;
import com.parksmart.dto.AssistantResponse.Criteria;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Assistant intelligent : extraction par règles, recommandations issues de la base, garde-fou. */
class AssistantServiceTest {

    private final RuleBasedCriteriaExtractor rules = new RuleBasedCriteriaExtractor();
    private final List<String> zones = List.of("Centre-ville", "Médina", "Université");
    private final List<String> cities = List.of("Sfax", "Tunis");
    private final LocalDateTime now = LocalDateTime.of(2026, 12, 4, 9, 30);

    @Test
    void extractionDeLaPhraseDuCahierDesCharges() {
        Criteria c = rules.extract("Je cherche un parking près du centre-ville pour trois heures avec un budget limité.",
                zones, cities, now);
        assertEquals("Centre-ville", c.zone());
        assertEquals(3, c.durationHours());
        assertTrue(c.preferCheapest());
        assertNull(c.maxBudget());
    }

    @Test
    void extractionBudgetHeureEtType() {
        Criteria c = rules.extract("Demain à 14h, place électrique à la médina pendant 2h, max 10 DT", zones, cities, now);
        assertEquals("Médina", c.zone());
        assertEquals(2, c.durationHours());
        assertEquals(new BigDecimal("10"), c.maxBudget());
        assertEquals("ELECTRIQUE", c.spotType());
        assertEquals(LocalDateTime.of(2026, 12, 5, 14, 0), c.startTime());
    }

    @Test
    void synonymesDeZone() {
        assertEquals("Université", rules.extract("un parking à la fac toute la journée", zones, cities, now).zone());
        assertEquals(8, rules.extract("un parking à la fac toute la journée", zones, cities, now).durationHours());
    }

    @Test
    void modeSecoursRecommandeUniquementDesParkingsReels() {
        TestSupport t = TestSupport.withData();
        AssistantResponse r = t.ctx.assistantService.ask("Un parking au centre-ville pour 3 heures pas cher");
        assertEquals("FALLBACK", r.mode());
        assertFalse(r.aiAvailable());
        assertNotNull(r.notice(), "le mode secours est clairement signalé");
        assertFalse(r.recommendations().isEmpty());
        var reco = r.recommendations().get(0);
        assertEquals("Parking Centre Test", reco.name());          // donnée réelle de la base
        assertEquals(new BigDecimal("7.50"), reco.estimatedPrice()); // 3 h x 2.50 calculé par PricingService
        assertTrue(r.answer().contains("Parking Centre Test"));
    }

    @Test
    void aucuneDisponibiliteNestInventee() {
        TestSupport t = TestSupport.withData();
        // Médina : 1 seule place ; on l'occupe puis on demande la Médina
        t.ctx.reservationService.create(t.driver(), new com.parksmart.dto.ReservationRequest(t.medinaSpot1,
                LocalDateTime.now(), 4, null, null));
        AssistantResponse r = t.ctx.assistantService.ask("parking à la médina pour 2 heures");
        assertTrue(r.recommendations().stream().noneMatch(x -> x.name().contains("Medina")));
        assertTrue(r.answer().contains("élargie"), r.answer());
    }

    @Test
    void gardeFouRejetteUnMontantInvente() {
        var reco = new AssistantResponse.Recommendation(1L, "P", "a", "Sfax", "Centre-ville", 3,
                new BigDecimal("2.50"), new BigDecimal("7.50"), 3, true, false, List.of());
        assertTrue(AnswerGuard.isGrounded("Le parking P coûte 7,50 TND (2.50 TND/h).", List.of(reco), null));
        assertFalse(AnswerGuard.isGrounded("Le parking P coûte seulement 3 TND.", List.of(reco), null));
    }

    @Test
    void lectureDeLaReponseGemini() throws Exception {
        String json = """
                {"candidates":[{"content":{"parts":[{"text":"réflexion","thought":true},{"text":"{\\"zone\\":\\"Centre-ville\\"}"}]}}]}""";
        assertEquals("{\"zone\":\"Centre-ville\"}", GeminiClient.extractText(new ObjectMapper().readTree(json)));
        assertThrows(GeminiException.class, () -> GeminiClient.extractText(new ObjectMapper().readTree("{\"candidates\":[]}")));
    }

    @Test
    void fusionIgnoreLesZonesInventeesParLIa() {
        Criteria fromRules = new Criteria(null, "Centre-ville", 3, null, null, null, null, true, null);
        Criteria fromAi = new Criteria("Paris", "Zone Imaginaire", 500, null, "INCONNU", null, null, false, null);
        Criteria merged = AssistantService.merge(fromRules, fromAi, zones, cities);
        assertEquals("Centre-ville", merged.zone());
        assertNull(merged.city());
        assertEquals(3, merged.durationHours());
        assertNull(merged.spotType());
    }
}
