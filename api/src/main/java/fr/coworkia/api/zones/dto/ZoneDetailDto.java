package fr.coworkia.api.zones.dto;

import java.util.List;

/** Détail d'une salle : son résumé et la liste de ses postes. */
public record ZoneDetailDto(ZoneDto zone, List<EspaceDto> espaces) {
}
