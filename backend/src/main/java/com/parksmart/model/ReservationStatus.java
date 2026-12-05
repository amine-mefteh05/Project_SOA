package com.parksmart.model;

/** Statuts d'une réservation (mêmes valeurs que dans xml/reservation.xsd). */
public enum ReservationStatus {
    /** Réservation active : la place est bloquée sur la période. */
    CONFIRMEE,
    /** Réservation annulée : conservée dans l'historique, la place est libérée. */
    ANNULEE,
    /** Période écoulée : passage automatique par le planificateur. */
    TERMINEE
}
