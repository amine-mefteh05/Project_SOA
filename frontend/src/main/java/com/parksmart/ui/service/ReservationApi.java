package com.parksmart.ui.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.parksmart.ui.model.Reservation;
import com.parksmart.ui.model.Ticket;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static com.parksmart.ui.service.ApiClient.params;
import static com.parksmart.ui.service.ApiClient.query;

/** Réservations (ressource REST /reservations). */
public final class ReservationApi {

    private ReservationApi() {
    }

    public static Reservation create(long spotId, LocalDateTime start, int duration, String plate) {
        Map<String, Object> body = new HashMap<>();
        body.put("spotId", spotId);
        body.put("startTime", start);
        body.put("durationHours", duration);
        body.put("vehiclePlate", plate);
        return ApiClient.get().post("/reservations", body, Reservation.class);
    }

    public static List<Reservation> mine() {
        return ApiClient.get().get("/reservations/me", new TypeReference<>() {
        });
    }

    /** ADMIN : toutes les réservations avec filtres. */
    public static List<Reservation> all(Long parkingId, String status) {
        return ApiClient.get().get("/reservations" + query(params("parkingId", parkingId, "status", status)),
                new TypeReference<>() {
                });
    }

    public static Reservation get(long id) {
        return ApiClient.get().get("/reservations/" + id, Reservation.class);
    }

    /** Annulation : DELETE /reservations/{id} (annulation logique, historique conservé). */
    public static void cancel(long id) {
        ApiClient.get().delete("/reservations/" + id);
    }

    public static Ticket ticket(long reservationId) {
        return ApiClient.get().get("/reservations/" + reservationId + "/ticket", Ticket.class);
    }
}
