package fr.coworkia.api.zones.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import fr.coworkia.api.zones.domain.Zone;

public interface ZoneRepository extends JpaRepository<Zone, UUID> {

    /** Salles dans l'ordre du plan : ligne par ligne, de gauche à droite. */
    List<Zone> findBySiteIdOrderByPlanYAscPlanXAsc(UUID siteId);
}
