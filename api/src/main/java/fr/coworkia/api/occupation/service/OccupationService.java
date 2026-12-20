package fr.coworkia.api.occupation.service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import fr.coworkia.api.common.Creneau;
import fr.coworkia.api.common.RessourceIntrouvableException;
import fr.coworkia.api.common.securite.UtilisateurCourant;
import fr.coworkia.api.occupation.dto.HistoriqueDto;
import fr.coworkia.api.occupation.dto.OccupationDirectDto;
import fr.coworkia.api.occupation.repository.OccupationSnapshotRepository;
import fr.coworkia.api.occupation.repository.OccupationSnapshotRepository.TrancheSalle;
import fr.coworkia.api.zones.domain.EtatPoste;
import fr.coworkia.api.zones.domain.Site;
import fr.coworkia.api.zones.dto.EspaceDto;
import fr.coworkia.api.zones.repository.SiteRepository;
import fr.coworkia.api.zones.repository.ZoneRepository;
import fr.coworkia.api.zones.service.ZoneService;

/**
 * Suivi d'occupation pour les gestionnaires : en direct et sur l'historique.
 */
@Service
@Transactional(readOnly = true)
@PreAuthorize("hasAnyRole('GESTIONNAIRE', 'ADMIN')")
public class OccupationService {

    private final SiteRepository sites;
    private final ZoneRepository zones;
    private final ZoneService zoneService;
    private final OccupationSnapshotRepository releves;
    private final UtilisateurCourant utilisateurCourant;

    public OccupationService(SiteRepository sites, ZoneRepository zones, ZoneService zoneService,
                             OccupationSnapshotRepository releves, UtilisateurCourant utilisateurCourant) {
        this.sites = sites;
        this.zones = zones;
        this.zoneService = zoneService;
        this.releves = releves;
        this.utilisateurCourant = utilisateurCourant;
    }

    /** Occupation à l'instant présent, calculée comme l'état du plan (mêmes chiffres partout). */
    public OccupationDirectDto direct(UUID siteId) {
        utilisateurCourant.verifierAccesSite(siteId);
        List<EspaceDto> postes = zoneService.etatsDesPostes(siteId, Creneau.pourConsultation(null, null));

        List<OccupationDirectDto.Salle> salles = zones.findBySiteIdOrderByPlanYAscPlanXAsc(siteId).stream()
                .map(zone -> {
                    List<EspaceDto> actifs = postes.stream()
                            .filter(p -> p.zoneCode().equals(zone.getCode()) && p.actif())
                            .toList();
                    int occupes = (int) actifs.stream().filter(p -> p.etat() == EtatPoste.OCCUPE).count();
                    return new OccupationDirectDto.Salle(zone.getCode(), zone.getNom(), occupes, actifs.size(),
                            taux(occupes, actifs.size()));
                })
                .toList();

        int occupes = salles.stream().mapToInt(OccupationDirectDto.Salle::postesOccupes).sum();
        int actifs = salles.stream().mapToInt(OccupationDirectDto.Salle::postesActifs).sum();
        return new OccupationDirectDto(Instant.now(), occupes, actifs, taux(occupes, actifs), salles);
    }

    /**
     * Historique sur une période se terminant le jour {@code au} (aujourd'hui par défaut),
     * à partir des relevés du quart d'heure.
     */
    public HistoriqueDto historique(UUID siteId, Periode periode, LocalDate au) {
        utilisateurCourant.verifierAccesSite(siteId);
        Site site = sites.findById(siteId)
                .orElseThrow(() -> new RessourceIntrouvableException("Site introuvable."));
        ZoneId fuseau = ZoneId.of(site.getFuseauHoraire());
        LocalDate dernierJour = au != null ? au : LocalDate.now(fuseau);
        LocalDate premierJour = periode.premierJour(dernierJour);

        List<TrancheSalle> tranches = releves.agreger(siteId,
                premierJour.atStartOfDay(fuseau).toInstant(),
                dernierJour.plusDays(1).atStartOfDay(fuseau).toInstant(),
                periode.granularite(), fuseau.getId());

        // Une série par salle (l'ordre du plan est donné par la requête)
        Map<String, HistoriqueDto.Serie> parSalle = new LinkedHashMap<>();
        // Pour le site entier : somme des occupés et des postes, par tranche
        Map<LocalDateTime, long[]> totalSite = new TreeMap<>();

        for (TrancheSalle t : tranches) {
            LocalDateTime debut = LocalDateTime.parse(t.getTranche());
            long occupes = t.getOccupes().longValue();
            long total = t.getTotal().longValue();
            parSalle.computeIfAbsent(t.getZoneCode(),
                            code -> new HistoriqueDto.Serie(code, t.getZoneNom(), new ArrayList<>()))
                    .points()
                    .add(new HistoriqueDto.Point(debut, taux(occupes, total), arrondi(t.getTauxMax().doubleValue())));
            long[] somme = totalSite.computeIfAbsent(debut, d -> new long[2]);
            somme[0] += occupes;
            somme[1] += total;
        }

        List<HistoriqueDto.Point> pointsSite = totalSite.entrySet().stream()
                .map(e -> new HistoriqueDto.Point(e.getKey(), taux(e.getValue()[0], e.getValue()[1]), null))
                .toList();
        return new HistoriqueDto(periode, premierJour, dernierJour,
                periode.granularite().equals("hour") ? "HEURE" : "JOUR",
                pointsSite, List.copyOf(parSalle.values()));
    }

    /**
     * Export CSV de l'historique, au format attendu par Excel en français :
     * séparateur point-virgule, virgule décimale, encodage UTF-8 avec BOM.
     */
    public String exportCsv(UUID siteId, Periode periode, LocalDate au) {
        HistoriqueDto h = historique(siteId, periode, au);
        StringBuilder csv = new StringBuilder("\uFEFF");
        csv.append("Début de la tranche;Code salle;Salle;Taux moyen (%);Taux max (%)\r\n");
        for (HistoriqueDto.Point p : h.site()) {
            ligne(csv, p, "SITE", "Ensemble du site");
        }
        for (HistoriqueDto.Serie s : h.salles()) {
            for (HistoriqueDto.Point p : s.points()) {
                ligne(csv, p, s.code(), s.nom());
            }
        }
        return csv.toString();
    }

    private static void ligne(StringBuilder csv, HistoriqueDto.Point p, String code, String nom) {
        csv.append(p.debut().toString().replace('T', ' ')).append(';')
                .append(champ(code)).append(';')
                .append(champ(nom)).append(';')
                .append(decimal(p.tauxMoyen())).append(';')
                .append(p.tauxMax() == null ? "" : decimal(p.tauxMax()))
                .append("\r\n");
    }

    /** Protège les champs texte : guillemets si besoin, et neutralise les formules (=, +, -, @). */
    private static String champ(String valeur) {
        String v = valeur;
        if (!v.isEmpty() && "=+-@".indexOf(v.charAt(0)) >= 0) {
            v = "'" + v;
        }
        if (v.contains(";") || v.contains("\"") || v.contains("\n")) {
            v = '"' + v.replace("\"", "\"\"") + '"';
        }
        return v;
    }

    private static String decimal(double valeur) {
        return String.format(Locale.FRANCE, "%.1f", valeur);
    }

    private static double taux(long occupes, long total) {
        return total == 0 ? 0 : arrondi(100.0 * occupes / total);
    }

    private static double arrondi(double valeur) {
        return Math.round(valeur * 10) / 10.0;
    }
}
