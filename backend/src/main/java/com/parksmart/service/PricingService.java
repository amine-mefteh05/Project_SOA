package com.parksmart.service;

import com.parksmart.exception.BusinessValidationException;
import com.parksmart.model.Parking;
import com.parksmart.model.SpotType;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Règle de tarification (règle métier n°7 : prix cohérent avec le tarif du parking).
 * <pre>
 *   jours complets  = durée / 24      → facturés au tarif journalier (plafond)
 *   heures restantes = durée % 24     → min(heures × tarif horaire, tarif journalier)
 *   prix de base    = jours × tarif journalier + coût des heures restantes
 *   prix final      = prix de base × coefficient du type de place (arrondi à 2 décimales)
 * </pre>
 */
public class PricingService {

    public static final int MIN_DURATION = 1;
    public static final int MAX_DURATION = 72;
    public static final String CURRENCY = "TND";

    public PriceCalculation calculate(Parking parking, SpotType type, int durationHours) {
        if (durationHours < MIN_DURATION || durationHours > MAX_DURATION) {
            throw new BusinessValidationException("La durée doit être comprise entre " + MIN_DURATION + " et "
                    + MAX_DURATION + " heures (reçu : " + durationHours + ").");
        }
        SpotType spotType = type == null ? SpotType.STANDARD : type;
        BigDecimal hourly = parking.getHourlyRate();
        BigDecimal daily = parking.getDailyRate();

        int fullDays = durationHours / 24;
        int remaining = durationHours % 24;
        BigDecimal remainingCost = hourly.multiply(BigDecimal.valueOf(remaining)).min(daily);
        BigDecimal base = daily.multiply(BigDecimal.valueOf(fullDays)).add(remainingCost)
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal total = base.multiply(spotType.getMultiplier()).setScale(2, RoundingMode.HALF_UP);

        StringBuilder sb = new StringBuilder();
        if (fullDays > 0) {
            sb.append(fullDays).append(" jour(s) × ").append(daily).append(" ").append(CURRENCY).append(" + ");
        }
        sb.append(remaining).append(" h × ").append(hourly).append(" ").append(CURRENCY);
        if (hourly.multiply(BigDecimal.valueOf(remaining)).compareTo(daily) > 0) {
            sb.append(" (plafonné à ").append(daily).append(")");
        }
        sb.append(" = ").append(base).append(" ").append(CURRENCY)
                .append(" ; type ").append(spotType.getLabel()).append(" × ").append(spotType.getMultiplier())
                .append(" → ").append(total).append(" ").append(CURRENCY);

        return new PriceCalculation(durationHours, hourly, daily, spotType.getMultiplier(), fullDays, remaining,
                base, total, CURRENCY, sb.toString());
    }
}
