package fr.coworkia.api.zones.repository;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import fr.coworkia.api.zones.domain.Site;

public interface SiteRepository extends JpaRepository<Site, UUID> {
}
