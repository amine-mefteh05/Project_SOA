package com.parksmart.repository;

import com.parksmart.model.Ticket;

import java.util.Optional;

public class TicketRepository extends GenericRepository<Ticket> {

    private static final String FETCH = """
            SELECT t FROM Ticket t JOIN FETCH t.reservation r JOIN FETCH r.spot s
              JOIN FETCH s.parking p JOIN FETCH r.user u
            """;

    public TicketRepository(TransactionManager tm) {
        super(tm, Ticket.class);
    }

    public Optional<Ticket> findByReservationId(Long reservationId) {
        return em().createQuery(FETCH + " WHERE r.id = :id", Ticket.class)
                .setParameter("id", reservationId).getResultStream().findFirst();
    }

    public Optional<Ticket> findByTicketNumber(String number) {
        return em().createQuery(FETCH + " WHERE t.ticketNumber = :n", Ticket.class)
                .setParameter("n", number).getResultStream().findFirst();
    }

    public Optional<Ticket> findByQrToken(String token) {
        return em().createQuery(FETCH + " WHERE t.qrToken = :t", Ticket.class)
                .setParameter("t", token).getResultStream().findFirst();
    }
}
