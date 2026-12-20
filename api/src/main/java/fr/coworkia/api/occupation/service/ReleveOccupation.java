package fr.coworkia.api.occupation.service;

import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import fr.coworkia.api.occupation.repository.OccupationSnapshotRepository;
import fr.coworkia.api.zones.domain.Site;
import fr.coworkia.api.zones.repository.SiteRepository;

/**
 * Tâche planifiée : toutes les 15 minutes, enregistre l'occupation de chaque salle
 * de chaque site ouvert. C'est la source de l'historique jour / semaine / mois.
 *
 * L'instant est arrondi au quart d'heure (09:00, 09:15...) : les relevés de toutes
 * les salles sont alignés, et un relevé déclenché deux fois n'est enregistré qu'une fois.
 */
@Component
public class ReleveOccupation {

    private static final Logger LOG = LoggerFactory.getLogger(ReleveOccupation.class);

    private final SiteRepository sites;
    private final OccupationSnapshotRepository releves;
    private final OccupationProperties proprietes;

    public ReleveOccupation(SiteRepository sites, OccupationSnapshotRepository releves,
                            OccupationProperties proprietes) {
        this.sites = sites;
        this.releves = releves;
        this.proprietes = proprietes;
    }

    @Scheduled(cron = "${coworkia.occupation.cron:0 */15 * * * *}")
    @Transactional
    public void releverTousLesSites() {
        Instant instant = arrondiAuQuartDHeure(Instant.now());
        for (Site site : sites.findAll()) {
            ZonedDateTime local = instant.atZone(ZoneId.of(site.getFuseauHoraire()));
            if (!proprietes.estOuvert(local.getDayOfWeek(), local.toLocalTime())) {
                continue;
            }
            int nb = releves.enregistrerReleve(site.getId(), instant);
            LOG.debug("Relevé d'occupation {} à {} : {} salle(s)", site.getNom(), local, nb);
        }
    }

    static Instant arrondiAuQuartDHeure(Instant instant) {
        Instant minute = instant.truncatedTo(ChronoUnit.MINUTES);
        long minutes = minute.getEpochSecond() / 60;
        return Instant.ofEpochSecond((minutes - minutes % 15) * 60);
    }
}
