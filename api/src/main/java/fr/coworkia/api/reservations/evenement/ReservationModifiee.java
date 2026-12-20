package fr.coworkia.api.reservations.evenement;

import java.time.Instant;
import java.util.UUID;

/**
 * Événement Spring publié quand une réservation est créée ou annulée.
 * Il n'est traité qu'après la validation de la transaction (AFTER_COMMIT) :
 * on n'annonce jamais une réservation qui aurait finalement été refusée.
 */
public record ReservationModifiee(
        Type type,
        UUID siteId,
        UUID espaceId,
        String espaceCode,
        String zoneCode,
        Instant debut,
        Instant fin) {

    public enum Type {
        CREEE,
        ANNULEE
    }
}
