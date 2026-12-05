package com.parksmart.repository;

import com.parksmart.model.Reservation;
import com.parksmart.model.ReservationStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public class ReservationRepository extends GenericRepository<Reservation> {

    private static final String FETCH = """
            SELECT r FROM Reservation r
              JOIN FETCH r.spot s JOIN FETCH s.parking p JOIN FETCH r.user u
              LEFT JOIN FETCH r.ticket t
            """;

    public ReservationRepository(TransactionManager tm) {
        super(tm, Reservation.class);
    }

    public Optional<Reservation> findDetailedById(Long id) {
        return em().createQuery(FETCH + " WHERE r.id = :id", Reservation.class)
                .setParameter("id", id).getResultStream().findFirst();
    }

    public Optional<Reservation> findByReference(String reference) {
        return em().createQuery(FETCH + " WHERE r.reference = :ref", Reservation.class)
                .setParameter("ref", reference).getResultStream().findFirst();
    }

    /** Recherche multicritère (critères null ignorés), réservations les plus récentes en premier. */
    public List<Reservation> search(Long userId, Long parkingId, ReservationStatus status) {
        return em().createQuery(FETCH + """
                        WHERE (:userId IS NULL OR u.id = :userId)
                          AND (:parkingId IS NULL OR p.id = :parkingId)
                          AND (:status IS NULL OR r.status = :status)
                        ORDER BY r.startTime DESC""", Reservation.class)
                .setParameter("userId", userId)
                .setParameter("parkingId", parkingId)
                .setParameter("status", status)
                .getResultList();
    }

    /**
     * Règle métier n°4 : réservations CONFIRMÉES de la place qui chevauchent [start, end[.
     * Condition de chevauchement : r.start &lt; end ET r.end &gt; start.
     */
    public List<Reservation> findOverlapping(Long spotId, LocalDateTime start, LocalDateTime end, Long excludeReservationId) {
        return em().createQuery("""
                        SELECT r FROM Reservation r
                        WHERE r.spot.id = :spotId
                          AND r.status = com.parksmart.model.ReservationStatus.CONFIRMEE
                          AND r.startTime < :end AND r.endTime > :start
                          AND (:exclude IS NULL OR r.id <> :exclude)""", Reservation.class)
                .setParameter("spotId", spotId)
                .setParameter("start", start)
                .setParameter("end", end)
                .setParameter("exclude", excludeReservationId)
                .getResultList();
    }

    /** Identifiants des places occupées (réservation confirmée) sur la période, éventuellement pour un parking. */
    public Set<Long> findOccupiedSpotIds(Long parkingId, LocalDateTime start, LocalDateTime end) {
        return new HashSet<>(em().createQuery("""
                        SELECT DISTINCT r.spot.id FROM Reservation r
                        WHERE r.status = com.parksmart.model.ReservationStatus.CONFIRMEE
                          AND r.startTime < :end AND r.endTime > :start
                          AND (:parkingId IS NULL OR r.spot.parking.id = :parkingId)""", Long.class)
                .setParameter("start", start)
                .setParameter("end", end)
                .setParameter("parkingId", parkingId)
                .getResultList());
    }

    public long countByStatus(ReservationStatus status) {
        return em().createQuery("SELECT COUNT(r) FROM Reservation r WHERE r.status = :s", Long.class)
                .setParameter("s", status).getSingleResult();
    }

    public long countBySpot(Long spotId) {
        return em().createQuery("SELECT COUNT(r) FROM Reservation r WHERE r.spot.id = :id", Long.class)
                .setParameter("id", spotId).getSingleResult();
    }

    public long countByParking(Long parkingId) {
        return em().createQuery("SELECT COUNT(r) FROM Reservation r WHERE r.spot.parking.id = :id", Long.class)
                .setParameter("id", parkingId).getSingleResult();
    }

    public long countByUser(Long userId) {
        return em().createQuery("SELECT COUNT(r) FROM Reservation r WHERE r.user.id = :id", Long.class)
                .setParameter("id", userId).getSingleResult();
    }

    /** Revenus estimés : somme des prix des réservations confirmées et terminées (les annulées sont exclues). */
    public BigDecimal sumRevenue() {
        BigDecimal sum = em().createQuery("""
                        SELECT SUM(r.price) FROM Reservation r
                        WHERE r.status <> com.parksmart.model.ReservationStatus.ANNULEE""", BigDecimal.class)
                .getSingleResult();
        return sum == null ? BigDecimal.ZERO : sum;
    }

    /** Par parking : [parkingId, nombre de réservations non annulées, revenu]. */
    public List<Object[]> statsPerParking() {
        return em().createQuery("""
                        SELECT r.spot.parking.id, COUNT(r), SUM(r.price) FROM Reservation r
                        WHERE r.status <> com.parksmart.model.ReservationStatus.ANNULEE
                        GROUP BY r.spot.parking.id""", Object[].class)
                .getResultList();
    }

    /** Réservations créées depuis une date (pour le graphique d'activité). */
    public List<Reservation> findStartingSince(LocalDateTime from) {
        return em().createQuery("SELECT r FROM Reservation r WHERE r.startTime >= :from ORDER BY r.startTime",
                        Reservation.class)
                .setParameter("from", from).getResultList();
    }

    /** Passe en TERMINEE les réservations confirmées dont la période est écoulée. */
    public int markCompleted(LocalDateTime now) {
        return em().createQuery("""
                        UPDATE Reservation r SET r.status = com.parksmart.model.ReservationStatus.TERMINEE,
                               r.version = r.version + 1
                        WHERE r.status = com.parksmart.model.ReservationStatus.CONFIRMEE AND r.endTime <= :now""")
                .setParameter("now", now).executeUpdate();
    }
}
