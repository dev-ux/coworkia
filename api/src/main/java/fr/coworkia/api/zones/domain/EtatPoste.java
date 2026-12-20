package fr.coworkia.api.zones.domain;

/**
 * État d'un poste sur un créneau donné. Calculé à partir des réservations,
 * jamais stocké.
 */
public enum EtatPoste {
    /** Aucune réservation confirmée sur le créneau. */
    LIBRE,
    /** Une réservation confirmée chevauche le créneau. */
    RESERVE,
    /** Une réservation confirmée chevauche le créneau et est en cours en ce moment. */
    OCCUPE
}
