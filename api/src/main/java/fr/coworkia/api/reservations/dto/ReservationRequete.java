package fr.coworkia.api.reservations.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

import jakarta.validation.constraints.NotNull;

/**
 * Demande de réservation. Pas d'identifiant d'utilisateur : on réserve toujours
 * pour soi-même, l'utilisateur est celui du jeton.
 */
public record ReservationRequete(
        @NotNull(message = "Choisissez un poste.")
        UUID espaceId,

        @NotNull(message = "Indiquez l'heure de début (exemple : 2027-01-07T09:00:00+01:00).")
        OffsetDateTime debut,

        @NotNull(message = "Indiquez l'heure de fin (exemple : 2027-01-07T12:00:00+01:00).")
        OffsetDateTime fin) {
}
