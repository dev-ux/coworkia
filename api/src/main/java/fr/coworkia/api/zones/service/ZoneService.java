package fr.coworkia.api.zones.service;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import fr.coworkia.api.common.Creneau;
import fr.coworkia.api.common.RessourceIntrouvableException;
import fr.coworkia.api.common.securite.UtilisateurCourant;
import fr.coworkia.api.zones.domain.Espace;
import fr.coworkia.api.zones.domain.EtatPoste;
import fr.coworkia.api.zones.domain.EtatZone;
import fr.coworkia.api.zones.domain.Zone;
import fr.coworkia.api.zones.dto.EspaceDto;
import fr.coworkia.api.zones.dto.SiteDto;
import fr.coworkia.api.zones.dto.ZoneDetailDto;
import fr.coworkia.api.zones.dto.ZoneDto;
import fr.coworkia.api.zones.repository.EspaceRepository;
import fr.coworkia.api.zones.repository.EspaceRepository.PosteReserve;
import fr.coworkia.api.zones.repository.SiteRepository;
import fr.coworkia.api.zones.repository.ZoneRepository;

/**
 * Consultation du site : salles, postes et leur état sur un créneau.
 *
 * Toutes les vues (plan, détail d'une salle, liste) reposent sur le même calcul,
 * {@link #etatsDesPostes}, ce qui garantit que le plan et la vue liste affichent
 * exactement les mêmes informations (exigence d'accessibilité RGAA : alternative équivalente).
 * Deux requêtes seulement, quel que soit le nombre de postes.
 */
@Service
@Transactional(readOnly = true)
public class ZoneService {

    private final SiteRepository sites;
    private final ZoneRepository zones;
    private final EspaceRepository espaces;
    private final UtilisateurCourant utilisateurCourant;

    public ZoneService(SiteRepository sites, ZoneRepository zones, EspaceRepository espaces,
                       UtilisateurCourant utilisateurCourant) {
        this.sites = sites;
        this.zones = zones;
        this.espaces = espaces;
        this.utilisateurCourant = utilisateurCourant;
    }

    public SiteDto site(UUID siteId) {
        utilisateurCourant.verifierAccesSite(siteId);
        var site = sites.findById(siteId)
                .orElseThrow(() -> new RessourceIntrouvableException("Site introuvable."));
        int capaciteTotale = zones.findBySiteIdOrderByPlanYAscPlanXAsc(siteId).stream()
                .mapToInt(Zone::getCapacite)
                .sum();
        return new SiteDto(site.getId(), site.getNom(), site.getAdresse(), site.getFuseauHoraire(), capaciteTotale);
    }

    /** Les salles du plan avec leur nombre de postes libres. */
    public List<ZoneDto> zones(UUID siteId, Creneau creneau, boolean pmrSeulement) {
        utilisateurCourant.verifierAccesSite(siteId);
        Map<String, List<EspaceDto>> parCodeZone = etatsDesPostes(siteId, creneau).stream()
                .collect(Collectors.groupingBy(EspaceDto::zoneCode));
        return zones.findBySiteIdOrderByPlanYAscPlanXAsc(siteId).stream()
                .map(zone -> resume(zone, parCodeZone.getOrDefault(zone.getCode(), List.of()), pmrSeulement))
                .toList();
    }

    /** Une salle et ses postes. */
    public ZoneDetailDto zone(UUID siteId, UUID zoneId, Creneau creneau, boolean pmrSeulement) {
        utilisateurCourant.verifierAccesSite(siteId);
        Zone zone = zones.findById(zoneId)
                .filter(z -> z.getSiteId().equals(siteId))
                .orElseThrow(() -> new RessourceIntrouvableException("Salle introuvable sur ce site."));
        List<EspaceDto> postesDeLaZone = etatsDesPostes(siteId, creneau).stream()
                .filter(e -> e.zoneCode().equals(zone.getCode()))
                .toList();
        return new ZoneDetailDto(
                resume(zone, postesDeLaZone, pmrSeulement),
                postesDeLaZone.stream().filter(filtrePmr(pmrSeulement)).toList());
    }

    /** Tous les postes du site, pour la vue liste (filtrables). */
    public List<EspaceDto> espaces(UUID siteId, Creneau creneau, boolean pmrSeulement, boolean disponiblesSeulement) {
        utilisateurCourant.verifierAccesSite(siteId);
        return etatsDesPostes(siteId, creneau).stream()
                .filter(filtrePmr(pmrSeulement))
                .filter(e -> !disponiblesSeulement || e.reservable())
                .toList();
    }

    /** Cœur du module : l'état de chaque poste du site sur le créneau. */
    public List<EspaceDto> etatsDesPostes(UUID siteId, Creneau creneau) {
        Map<UUID, Boolean> reserves = espaces
                .findPostesReserves(siteId, creneau.debut(), creneau.fin(), Instant.now()).stream()
                .collect(Collectors.toMap(PosteReserve::getEspaceId, PosteReserve::getEnCours));

        return espaces.findAllDuSite(siteId).stream()
                .map(espace -> versDto(espace, etat(reserves.get(espace.getId()))))
                .toList();
    }

    static EspaceDto versDto(Espace e, EtatPoste etat) {
        return new EspaceDto(
                e.getId(), e.getCode(), e.getNumero(),
                e.getZone().getCode(), e.getZone().getNom(),
                e.isAccessiblePmr(), List.copyOf(e.getEquipements()), e.isActif(),
                etat, e.isActif() && etat == EtatPoste.LIBRE,
                e.getPlanX(), e.getPlanY());
    }

    private static EtatPoste etat(Boolean enCours) {
        if (enCours == null) {
            return EtatPoste.LIBRE;
        }
        return enCours ? EtatPoste.OCCUPE : EtatPoste.RESERVE;
    }

    private static ZoneDto resume(Zone zone, List<EspaceDto> postes, boolean pmrSeulement) {
        List<EspaceDto> concernes = postes.stream()
                .filter(EspaceDto::actif)
                .filter(filtrePmr(pmrSeulement))
                .toList();
        int libres = (int) concernes.stream().filter(EspaceDto::reservable).count();
        return new ZoneDto(
                zone.getId(), zone.getCode(), zone.getNom(), zone.getCapacite(),
                concernes.size(), libres, EtatZone.selon(libres, concernes.size()),
                zone.getPlanX(), zone.getPlanY());
    }

    private static Predicate<EspaceDto> filtrePmr(boolean pmrSeulement) {
        return e -> !pmrSeulement || e.accessiblePmr();
    }
}
