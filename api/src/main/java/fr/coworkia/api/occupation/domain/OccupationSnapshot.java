package fr.coworkia.api.occupation.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Relevé d'occupation d'une salle à un instant donné (toutes les 15 min).
 * Les graphiques d'historique lisent ces relevés agrégés plutôt que toutes les
 * réservations : quelques centaines de lignes au lieu de plusieurs milliers.
 * Les relevés sont écrits par une requête SQL (voir OccupationSnapshotRepository),
 * l'entité sert à la lecture.
 */
@Entity
@Table(name = "occupation_snapshot")
public class OccupationSnapshot {

    @Id
    private UUID id;

    @Column(name = "site_id", nullable = false)
    private UUID siteId;

    @Column(name = "zone_id", nullable = false)
    private UUID zoneId;

    @Column(nullable = false)
    private Instant horodatage;

    @Column(name = "nb_occupes", nullable = false)
    private int nbOccupes;

    @Column(name = "nb_total", nullable = false)
    private int nbTotal;

    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal taux;

    protected OccupationSnapshot() {
        // pour JPA
    }

    public UUID getId() {
        return id;
    }

    public UUID getSiteId() {
        return siteId;
    }

    public UUID getZoneId() {
        return zoneId;
    }

    public Instant getHorodatage() {
        return horodatage;
    }

    public int getNbOccupes() {
        return nbOccupes;
    }

    public int getNbTotal() {
        return nbTotal;
    }

    public BigDecimal getTaux() {
        return taux;
    }
}
