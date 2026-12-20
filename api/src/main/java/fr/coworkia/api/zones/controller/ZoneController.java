package fr.coworkia.api.zones.controller;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.format.annotation.DateTimeFormat.ISO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import fr.coworkia.api.common.Creneau;
import fr.coworkia.api.zones.dto.EspaceDto;
import fr.coworkia.api.zones.dto.SiteDto;
import fr.coworkia.api.zones.dto.ZoneDetailDto;
import fr.coworkia.api.zones.dto.ZoneDto;
import fr.coworkia.api.zones.service.ZoneService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;

/**
 * Consultation du site. Le créneau (debut, fin) est optionnel :
 * sans lui, l'état renvoyé est celui de l'instant présent.
 * Dates au format ISO 8601 avec fuseau, par exemple 2027-01-07T09:00:00+01:00.
 */
@RestController
@RequestMapping("/api/sites/{siteId}")
@Tag(name = "Zones et postes")
public class ZoneController {

    private final ZoneService zoneService;

    public ZoneController(ZoneService zoneService) {
        this.zoneService = zoneService;
    }

    @GetMapping
    @Operation(summary = "Informations du site")
    public SiteDto site(@PathVariable UUID siteId) {
        return zoneService.site(siteId);
    }

    @GetMapping("/zones")
    @Operation(summary = "Salles du plan avec leur nombre de postes libres sur le créneau")
    public List<ZoneDto> zones(
            @PathVariable UUID siteId,
            @Parameter(description = "Début du créneau (ISO 8601)") @RequestParam(required = false) @DateTimeFormat(iso = ISO.DATE_TIME) OffsetDateTime debut,
            @Parameter(description = "Fin du créneau (ISO 8601)") @RequestParam(required = false) @DateTimeFormat(iso = ISO.DATE_TIME) OffsetDateTime fin,
            @Parameter(description = "Ne compter que les postes accessibles PMR") @RequestParam(defaultValue = "false") boolean pmr) {
        return zoneService.zones(siteId, Creneau.pourConsultation(debut, fin), pmr);
    }

    @GetMapping("/zones/{zoneId}")
    @Operation(summary = "Détail d'une salle et état de chacun de ses postes")
    public ZoneDetailDto zone(
            @PathVariable UUID siteId,
            @PathVariable UUID zoneId,
            @RequestParam(required = false) @DateTimeFormat(iso = ISO.DATE_TIME) OffsetDateTime debut,
            @RequestParam(required = false) @DateTimeFormat(iso = ISO.DATE_TIME) OffsetDateTime fin,
            @RequestParam(defaultValue = "false") boolean pmr) {
        return zoneService.zone(siteId, zoneId, Creneau.pourConsultation(debut, fin), pmr);
    }

    @GetMapping("/espaces")
    @Operation(summary = "Tous les postes du site (vue liste), filtrables")
    public List<EspaceDto> espaces(
            @PathVariable UUID siteId,
            @RequestParam(required = false) @DateTimeFormat(iso = ISO.DATE_TIME) OffsetDateTime debut,
            @RequestParam(required = false) @DateTimeFormat(iso = ISO.DATE_TIME) OffsetDateTime fin,
            @RequestParam(defaultValue = "false") boolean pmr,
            @Parameter(description = "Ne renvoyer que les postes réservables sur le créneau") @RequestParam(defaultValue = "false") boolean disponibles) {
        return zoneService.espaces(siteId, Creneau.pourConsultation(debut, fin), pmr, disponibles);
    }
}
