package com.parksmart.service;

import com.parksmart.exception.BusinessValidationException;
import com.parksmart.model.Parking;
import com.parksmart.model.SpotType;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Règle métier n°7 : prix cohérent avec le tarif du parking. */
class PricingServiceTest {

    private final PricingService pricing = new PricingService();
    private final Parking parking = parking("2.50", "18.00");

    @Test
    void prixHoraireSimple() {
        assertEquals(new BigDecimal("5.00"), pricing.calculate(parking, SpotType.STANDARD, 2).totalPrice());
    }

    @Test
    void plafondJournalierAppliqueSurLesHeuresRestantes() {
        // 8 h x 2.50 = 20.00 > plafond 18.00
        assertEquals(new BigDecimal("18.00"), pricing.calculate(parking, SpotType.STANDARD, 8).totalPrice());
    }

    @Test
    void joursCompletsPlusHeuresRestantes() {
        // 26 h = 1 jour (18.00) + 2 h (5.00) = 23.00
        PriceCalculation c = pricing.calculate(parking, SpotType.STANDARD, 26);
        assertEquals(1, c.fullDays());
        assertEquals(2, c.remainingHours());
        assertEquals(new BigDecimal("23.00"), c.totalPrice());
    }

    @Test
    void coefficientsParTypeDePlace() {
        assertEquals(new BigDecimal("15.63"), pricing.calculate(parking, SpotType.ELECTRIQUE, 5).totalPrice()); // 12.50 x 1.25
        assertEquals(new BigDecimal("2.50"), pricing.calculate(parking, SpotType.PMR, 2).totalPrice());         // 5.00 x 0.50
        assertEquals(new BigDecimal("4.00"), pricing.calculate(parking, SpotType.COMPACT, 2).totalPrice());     // 5.00 x 0.80
    }

    @Test
    void dureeHorsBornesRefusee() {
        assertThrows(BusinessValidationException.class, () -> pricing.calculate(parking, SpotType.STANDARD, 0));
        assertThrows(BusinessValidationException.class, () -> pricing.calculate(parking, SpotType.STANDARD, 73));
    }

    private static Parking parking(String hourly, String daily) {
        Parking p = new Parking();
        p.setHourlyRate(new BigDecimal(hourly));
        p.setDailyRate(new BigDecimal(daily));
        return p;
    }
}
