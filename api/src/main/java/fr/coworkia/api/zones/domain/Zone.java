package fr.coworkia.api.zones.domain;

import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Une salle du site (Atlas, Boréal...). planX / planY : position dans la grille du plan.
 * Le site est gardé sous forme d'identifiant : on n'a jamais besoin de charger le site
 * en même temps que ses salles.
 */
@Entity
@Table(name = "zone")
public class Zone {

    @Id
    private UUID id;

    @Column(name = "site_id", nullable = false)
    private UUID siteId;

    @Column(nullable = false, length = 2)
    private String code;

    @Column(nullable = false)
    private String nom;

    @Column(nullable = false)
    private int capacite;

    @Column(name = "plan_x", nullable = false)
    private int planX;

    @Column(name = "plan_y", nullable = false)
    private int planY;

    protected Zone() {
        // pour JPA
    }

    public UUID getId() {
        return id;
    }

    public UUID getSiteId() {
        return siteId;
    }

    public String getCode() {
        return code;
    }

    public String getNom() {
        return nom;
    }

    public int getCapacite() {
        return capacite;
    }

    public int getPlanX() {
        return planX;
    }

    public int getPlanY() {
        return planY;
    }
}
