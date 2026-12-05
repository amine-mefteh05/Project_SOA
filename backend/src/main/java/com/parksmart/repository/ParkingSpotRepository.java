package com.parksmart.repository;

import com.parksmart.model.ParkingSpot;
import com.parksmart.model.SpotStatus;
import com.parksmart.model.SpotType;
import jakarta.persistence.LockModeType;

import java.util.List;
import java.util.Optional;

public class ParkingSpotRepository extends GenericRepository<ParkingSpot> {

    public ParkingSpotRepository(TransactionManager tm) {
        super(tm, ParkingSpot.class);
    }

    public List<ParkingSpot> search(Long parkingId, SpotType type, SpotStatus status) {
        return em().createQuery("""
                        SELECT s FROM ParkingSpot s JOIN FETCH s.parking p
                        WHERE (:parkingId IS NULL OR p.id = :parkingId)
                          AND (:type IS NULL OR s.type = :type)
                          AND (:status IS NULL OR s.status = :status)
                        ORDER BY p.name, s.code""", ParkingSpot.class)
                .setParameter("parkingId", parkingId)
                .setParameter("type", type)
                .setParameter("status", status)
                .getResultList();
    }

    public List<ParkingSpot> findByParking(Long parkingId) {
        return search(parkingId, null, null);
    }

    /**
     * Lecture de la place avec un verrou pessimiste (SELECT ... FOR UPDATE).
     * Deux réservations simultanées sur la même place sont ainsi sérialisées :
     * la seconde attend la fin de la première transaction avant de vérifier les chevauchements.
     */
    public Optional<ParkingSpot> findByIdForUpdate(Long id) {
        return Optional.ofNullable(em().find(ParkingSpot.class, id, LockModeType.PESSIMISTIC_WRITE));
    }

    public boolean existsByParkingAndCode(Long parkingId, String code, Long excludeSpotId) {
        return em().createQuery("""
                        SELECT COUNT(s) FROM ParkingSpot s
                        WHERE s.parking.id = :parkingId AND UPPER(s.code) = UPPER(:code)
                          AND (:exclude IS NULL OR s.id <> :exclude)""", Long.class)
                .setParameter("parkingId", parkingId)
                .setParameter("code", code)
                .setParameter("exclude", excludeSpotId)
                .getSingleResult() > 0;
    }

    public long countByStatus(SpotStatus status) {
        return em().createQuery("SELECT COUNT(s) FROM ParkingSpot s WHERE s.status = :status", Long.class)
                .setParameter("status", status).getSingleResult();
    }

    /** Nombre de places par parking : [parkingId, total, enService]. */
    public List<Object[]> countSpotsPerParking() {
        return em().createQuery("""
                        SELECT s.parking.id, COUNT(s),
                               SUM(CASE WHEN s.status = com.parksmart.model.SpotStatus.EN_SERVICE THEN 1 ELSE 0 END)
                        FROM ParkingSpot s GROUP BY s.parking.id""", Object[].class)
                .getResultList();
    }
}
