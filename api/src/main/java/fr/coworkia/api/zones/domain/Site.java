package fr.coworkia.api.zones.domain;

import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Un lieu Coworkia. Un seul pour le MVP : Paris République. */
@Entity
@Table(name = "site")
public class Site {

    @Id
    private UUID id;

    @Column(nullable = false)
    private String nom;

    @Column(nullable = false)
    private String adresse;

    @Column(name = "fuseau_horaire", nullable = false)
    private String fuseauHoraire;

    protected Site() {
        // pour JPA
    }

    public UUID getId() {
        return id;
    }

    public String getNom() {
        return nom;
    }

    public String getAdresse() {
        return adresse;
    }

    public String getFuseauHoraire() {
        return fuseauHoraire;
    }
}
