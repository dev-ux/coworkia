package fr.coworkia.api.zones.dto;

import java.util.UUID;

import fr.coworkia.api.zones.domain.EtatZone;

/**
 * Une salle sur le plan, avec son nombre de postes libres sur le créneau
 * (« Atlas, 14 postes libres sur 20 »).
 *
 * @param postesReservables postes actifs (et PMR si le filtre est demandé)
 * @param postesLibres      parmi eux, ceux qui sont libres sur le créneau
 */
public record ZoneDto(
        UUID id,
        String code,
        String nom,
        int capacite,
        int postesReservables,
        int postesLibres,
        EtatZone etat,
        int planX,
        int planY) {
}
