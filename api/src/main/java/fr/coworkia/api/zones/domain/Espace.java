package fr.coworkia.api.zones.domain;

import java.util.List;
import java.util.UUID;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** Un poste de travail (AT-07...), réservable par une seule personne à la fois. */
@Entity
@Table(name = "espace")
public class Espace {

    @Id
    private UUID id;

    @Column(name = "site_id", nullable = false)
    private UUID siteId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "zone_id", nullable = false)
    private Zone zone;

    @Column(nullable = false)
    private String code;

    @Column(nullable = false)
    private int numero;

    @Column(name = "accessible_pmr", nullable = false)
    private boolean accessiblePmr;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(nullable = false, columnDefinition = "text[]")
    private List<String> equipements;

    @Column(nullable = false)
    private boolean actif;

    @Column(name = "plan_x", nullable = false)
    private int planX;

    @Column(name = "plan_y", nullable = false)
    private int planY;

    protected Espace() {
        // pour JPA
    }

    public void activer() {
        this.actif = true;
    }

    /** Un poste désactivé (maintenance...) reste visible mais n'est plus réservable. */
    public void desactiver() {
        this.actif = false;
    }

    public UUID getId() {
        return id;
    }

    public UUID getSiteId() {
        return siteId;
    }

    public Zone getZone() {
        return zone;
    }

    public String getCode() {
        return code;
    }

    public int getNumero() {
        return numero;
    }

    public boolean isAccessiblePmr() {
        return accessiblePmr;
    }

    public List<String> getEquipements() {
        return equipements;
    }

    public boolean isActif() {
        return actif;
    }

    public int getPlanX() {
        return planX;
    }

    public int getPlanY() {
        return planY;
    }
}
