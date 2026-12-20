package fr.coworkia.api.occupation.controller;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.UUID;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.format.annotation.DateTimeFormat.ISO;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import fr.coworkia.api.occupation.dto.HistoriqueDto;
import fr.coworkia.api.occupation.dto.OccupationDirectDto;
import fr.coworkia.api.occupation.service.OccupationService;
import fr.coworkia.api.occupation.service.Periode;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/occupation/sites/{siteId}")
@Tag(name = "Occupation (gestionnaire)")
public class OccupationController {

    private static final MediaType CSV = new MediaType("text", "csv", StandardCharsets.UTF_8);

    private final OccupationService occupationService;

    public OccupationController(OccupationService occupationService) {
        this.occupationService = occupationService;
    }

    @GetMapping
    @Operation(summary = "Occupation en direct, par salle",
               description = "À recharger quand un message arrive sur /topic/sites/{siteId}/occupation.")
    public OccupationDirectDto direct(@PathVariable UUID siteId) {
        return occupationService.direct(siteId);
    }

    @GetMapping("/historique")
    @Operation(summary = "Historique d'occupation (JOUR par heure, SEMAINE ou MOIS par jour)")
    public HistoriqueDto historique(
            @PathVariable UUID siteId,
            @RequestParam(defaultValue = "SEMAINE") Periode periode,
            @Parameter(description = "Dernier jour inclus (aujourd'hui par défaut), ex. 2027-01-07")
            @RequestParam(required = false) @DateTimeFormat(iso = ISO.DATE) LocalDate au) {
        return occupationService.historique(siteId, periode, au);
    }

    @GetMapping("/export.csv")
    @Operation(summary = "Export CSV de l'historique (séparateur ; et virgule décimale, pour Excel)")
    public ResponseEntity<String> exportCsv(
            @PathVariable UUID siteId,
            @RequestParam(defaultValue = "SEMAINE") Periode periode,
            @RequestParam(required = false) @DateTimeFormat(iso = ISO.DATE) LocalDate au) {
        String csv = occupationService.exportCsv(siteId, periode, au);
        String nomFichier = "occupation-" + periode.name().toLowerCase() + "-" + (au != null ? au : LocalDate.now()) + ".csv";
        return ResponseEntity.ok()
                .contentType(CSV)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(nomFichier).build().toString())
                .body(csv);
    }
}
