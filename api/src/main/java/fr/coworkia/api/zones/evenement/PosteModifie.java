package fr.coworkia.api.zones.evenement;

import java.util.UUID;

/** Événement publié quand un administrateur active ou désactive un poste. */
public record PosteModifie(UUID siteId, UUID espaceId, String espaceCode, String zoneCode, boolean actif) {
}
