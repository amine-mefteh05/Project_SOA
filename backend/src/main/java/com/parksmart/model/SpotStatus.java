package com.parksmart.model;

/**
 * État technique d'une place. La disponibilité « temps réel » n'est PAS stockée ici :
 * elle est calculée à partir des réservations confirmées sur la période demandée.
 */
public enum SpotStatus {
    EN_SERVICE,
    HORS_SERVICE
}
