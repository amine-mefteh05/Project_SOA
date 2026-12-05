package com.parksmart.ai;

import com.parksmart.dto.AssistantResponse.Recommendation;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Garde-fou anti-hallucination : le texte rédigé par Gemini est refusé s'il mentionne
 * un montant qui ne figure pas dans les données réelles transmises (prix estimés, tarifs, budget).
 */
public final class AnswerGuard {

    private static final Pattern AMOUNT = Pattern.compile("(\\d+(?:[.,]\\d{1,3})?)\\s*(?:TND|DT|dinars?)",
            Pattern.CASE_INSENSITIVE);

    private AnswerGuard() {
    }

    public static boolean isGrounded(String answer, List<Recommendation> recos, BigDecimal budget) {
        if (answer == null || answer.isBlank()) return false;
        List<BigDecimal> allowed = new ArrayList<>();
        for (Recommendation r : recos) {
            allowed.add(r.estimatedPrice());
            allowed.add(r.hourlyRate());
        }
        if (budget != null) allowed.add(budget);
        Matcher m = AMOUNT.matcher(answer);
        while (m.find()) {
            BigDecimal value = new BigDecimal(m.group(1).replace(',', '.'));
            boolean known = allowed.stream().anyMatch(a -> a != null && a.compareTo(value) == 0);
            if (!known) return false;
        }
        return true;
    }
}
