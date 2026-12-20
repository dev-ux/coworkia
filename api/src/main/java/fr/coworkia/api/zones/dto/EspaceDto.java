package fr.coworkia.api.zones.dto;

import java.util.List;
import java.util.UUID;

import fr.coworkia.api.zones.domain.EtatPoste;

/**
 * Un poste et son état sur le créneau demandé.
 * Contient tout ce qu'il faut à la vue liste (salle, poste, état, PMR) :
 * le front n'a pas à recouper plusieurs appels.
 *
 * @param reservable vrai si le poste est actif et libre sur le créneau
 */
public record EspaceDto(
        UUID id,
        String code,
        int numero,
        String zoneCode,
        String zoneNom,
        boolean accessiblePmr,
        List<String> equipements,
        boolean actif,
        EtatPoste etat,
        boolean reservable,
        int planX,
        int planY) {
}
