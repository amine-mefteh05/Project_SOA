package com.parksmart.ui.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.parksmart.ui.model.Parking;
import com.parksmart.ui.model.ParkingAvailability;
import com.parksmart.ui.model.Spot;
import com.parksmart.ui.model.Tariff;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static com.parksmart.ui.service.ApiClient.params;
import static com.parksmart.ui.service.ApiClient.query;

/** Parkings, places et tarifs (ressources REST /parkings, /spots, /tariffs). */
public final class ParkingApi {

    private ParkingApi() {
    }

    public static List<Parking> list(boolean includeInactive) {
        return ApiClient.get().get("/parkings" + query(params("all", includeInactive)), new TypeReference<>() {
        });
    }

    public static Parking get(long id) {
        return ApiClient.get().get("/parkings/" + id, Parking.class);
    }

    public static Map<String, List<String>> filters() {
        return ApiClient.get().get("/parkings/filters", new TypeReference<>() {
        });
    }

    public static List<ParkingAvailability> search(String city, String zone, String text, LocalDateTime start,
                                                   int duration, String spotType, BigDecimal maxPrice) {
        return ApiClient.get().get("/parkings/search" + query(params("city", city, "zone", zone, "q", text,
                "start", start, "duration", duration, "spotType", spotType, "maxPrice", maxPrice)), new TypeReference<>() {
        });
    }

    public static List<Spot> spotsWithAvailability(long parkingId, LocalDateTime start, int duration) {
        return ApiClient.get().get("/parkings/" + parkingId + "/spots" + query(params("start", start, "duration", duration)),
                new TypeReference<>() {
                });
    }

    public static Parking create(Map<String, Object> body) {
        return ApiClient.get().post("/parkings", body, Parking.class);
    }

    public static Parking update(long id, Map<String, Object> body) {
        return ApiClient.get().put("/parkings/" + id, body, Parking.class);
    }

    public static void delete(long id) {
        ApiClient.get().delete("/parkings/" + id);
    }

    // -------- Places
    public static List<Spot> spots(Long parkingId) {
        return ApiClient.get().get("/spots" + query(params("parkingId", parkingId)), new TypeReference<>() {
        });
    }

    public static Spot createSpot(Map<String, Object> body) {
        return ApiClient.get().post("/spots", body, Spot.class);
    }

    public static Spot updateSpot(long id, Map<String, Object> body) {
        return ApiClient.get().put("/spots/" + id, body, Spot.class);
    }

    public static void deleteSpot(long id) {
        ApiClient.get().delete("/spots/" + id);
    }

    // -------- Tarifs
    public static List<Tariff> tariffs() {
        return ApiClient.get().get("/tariffs", new TypeReference<>() {
        });
    }

    public static Tariff tariff(long parkingId) {
        return ApiClient.get().get("/tariffs/" + parkingId, Tariff.class);
    }

    public static Tariff updateTariff(long parkingId, BigDecimal hourly, BigDecimal daily) {
        return ApiClient.get().put("/tariffs/" + parkingId, Map.of("hourlyRate", hourly, "dailyRate", daily), Tariff.class);
    }
}
