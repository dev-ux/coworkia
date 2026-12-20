package fr.coworkia.api.occupation.dto;

import java.time.Instant;
import java.util.List;

/**
 * Occupation du site à l'instant présent (tableau de bord gestionnaire).
 * Un poste est compté occupé s'il a une réservation en cours.
 */
public record OccupationDirectDto(
        Instant horodatage,
        int postesOccupes,
        int postesActifs,
        double taux,
        List<Salle> salles) {

    public record Salle(String code, String nom, int postesOccupes, int postesActifs, double taux) {
    }
}
