package fr.coworkia.api.occupation.dto;

import java.time.Instant;
import java.util.UUID;

/**
 * Message envoyé aux écrans abonnés à /topic/sites/{siteId}/occupation.
 *
 * Volontairement léger : il dit quel poste a changé et sur quel créneau. Le front
 * décide s'il est concerné (le créneau affiché chevauche-t-il debut / fin ?) et,
 * si oui, recharge la salle concernée. Aucune donnée personnelle (pas de nom du membre).
 *
 * @param debut null pour un changement d'activation de poste (concerne tous les créneaux)
 * @param fin   idem
 */
public record MessageOccupation(
        Type type,
        UUID espaceId,
        String espaceCode,
        String zoneCode,
        Instant debut,
        Instant fin,
        Instant horodatage) {

    public enum Type {
        RESERVATION_CREEE,
        RESERVATION_ANNULEE,
        POSTE_ACTIVE,
        POSTE_DESACTIVE
    }
}
