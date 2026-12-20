package fr.coworkia.api.reservations.domain;

public enum StatutReservation {
    CONFIRMEE,
    ANNULEE,
    /** Créneau passé. Posé par la tâche ClotureReservations (et déjà affiché ainsi avant son passage). */
    TERMINEE
}
