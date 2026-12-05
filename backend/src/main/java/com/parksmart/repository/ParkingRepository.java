package com.parksmart.repository;

import com.parksmart.model.Parking;

import java.util.List;
import java.util.Optional;

public class ParkingRepository extends GenericRepository<Parking> {

    public ParkingRepository(TransactionManager tm) {
        super(tm, Parking.class);
    }

    public Optional<Parking> findByCode(String code) {
        return em().createQuery("SELECT p FROM Parking p WHERE p.code = :code", Parking.class)
                .setParameter("code", code)
                .getResultStream().findFirst();
    }

    /**
     * Recherche multicritère. Les critères null sont ignorés.
     *
     * @param text recherche libre dans le nom, l'adresse et la zone
     */
    public List<Parking> search(String city, String zone, String text, boolean activeOnly) {
        String pattern = text == null || text.isBlank() ? null : "%" + text.trim().toLowerCase() + "%";
        return em().createQuery("""
                        SELECT p FROM Parking p
                        WHERE (:city IS NULL OR LOWER(p.city) = LOWER(:city))
                          AND (:zone IS NULL OR LOWER(p.zone) = LOWER(:zone))
                          AND (:pattern IS NULL OR LOWER(p.name) LIKE :pattern
                               OR LOWER(p.address) LIKE :pattern OR LOWER(p.zone) LIKE :pattern)
                          AND (:activeOnly = FALSE OR p.active = TRUE)
                        ORDER BY p.name""", Parking.class)
                .setParameter("city", blankToNull(city))
                .setParameter("zone", blankToNull(zone))
                .setParameter("pattern", pattern)
                .setParameter("activeOnly", activeOnly)
                .getResultList();
    }

    public List<String> findDistinctCities() {
        return em().createQuery("SELECT DISTINCT p.city FROM Parking p ORDER BY p.city", String.class).getResultList();
    }

    public List<String> findDistinctZones() {
        return em().createQuery("SELECT DISTINCT p.zone FROM Parking p ORDER BY p.zone", String.class).getResultList();
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
