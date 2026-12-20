package fr.coworkia.api.reservations.dto;

import java.util.UUID;

/** Poste libre proposé quand le poste demandé vient d'être pris. */
public record PosteAlternatif(UUID espaceId, String code, String zoneNom, boolean accessiblePmr) {
}
