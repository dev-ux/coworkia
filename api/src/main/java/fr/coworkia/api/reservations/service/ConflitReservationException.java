package fr.coworkia.api.reservations.service;

import java.util.UUID;

import fr.coworkia.api.common.Creneau;

/**
 * Le poste n'est plus disponible sur ce créneau (réponse 409).
 * Porte de quoi proposer d'autres postes libres au membre.
 */
public class ConflitReservationException extends RuntimeException {

    private final UUID siteId;
    private final UUID espaceId;
    private final Creneau creneau;

    public ConflitReservationException(String message, UUID siteId, UUID espaceId, Creneau creneau) {
        super(message);
        this.siteId = siteId;
        this.espaceId = espaceId;
        this.creneau = creneau;
    }

    public UUID getSiteId() {
        return siteId;
    }

    public UUID getEspaceId() {
        return espaceId;
    }

    public Creneau getCreneau() {
        return creneau;
    }
}
