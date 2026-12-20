package fr.coworkia.api.zones.dto;

import java.util.UUID;

public record SiteDto(UUID id, String nom, String adresse, String fuseauHoraire, int capaciteTotale) {
}
