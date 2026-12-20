package fr.coworkia.api.reservations.domain;

public enum StatutReservation {
    CONFIRMEE,
    ANNULEE,
    /** Créneau passé. Calculé à l'affichage pour l'instant (voir ReservationDto). */
    TERMINEE
}
