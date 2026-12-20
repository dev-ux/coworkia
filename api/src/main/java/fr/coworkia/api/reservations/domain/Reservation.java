package fr.coworkia.api.reservations.domain;

import java.time.Instant;
import java.util.UUID;

import fr.coworkia.api.zones.domain.Espace;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

/**
 * Un utilisateur réserve un poste sur un créneau [debut, fin[.
 *
 * L'absence de double réservation est garantie par la base (contrainte d'exclusion
 * pas_de_chevauchement), pas seulement par le code : deux requêtes simultanées,
 * même sur deux instances de l'API, ne peuvent pas réserver le même poste.
 */
@Entity
@Table(name = "reservation")
public class Reservation {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "site_id", nullable = false)
    private UUID siteId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "espace_id", nullable = false)
    private Espace espace;

    @Column(name = "utilisateur_id", nullable = false)
    private UUID utilisateurId;

    @Column(nullable = false)
    private Instant debut;

    @Column(nullable = false)
    private Instant fin;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatutReservation statut = StatutReservation.CONFIRMEE;

    @Column(name = "cree_le", nullable = false, updatable = false)
    private Instant creeLe = Instant.now();

    @Column(name = "annulee_le")
    private Instant annuleeLe;

    /** Verrouillage optimiste : deux annulations simultanées ne s'écrasent pas. */
    @Version
    private long version;

    protected Reservation() {
        // pour JPA
    }

    public Reservation(Espace espace, UUID utilisateurId, Instant debut, Instant fin) {
        this.espace = espace;
        this.siteId = espace.getSiteId();
        this.utilisateurId = utilisateurId;
        this.debut = debut;
        this.fin = fin;
    }

    public boolean chevauche(Instant autreDebut, Instant autreFin) {
        return debut.isBefore(autreFin) && autreDebut.isBefore(fin);
    }

    public boolean estAnnulable(Instant maintenant) {
        return statut == StatutReservation.CONFIRMEE && fin.isAfter(maintenant);
    }

    public void annuler(Instant maintenant) {
        this.statut = StatutReservation.ANNULEE;
        this.annuleeLe = maintenant;
    }

    /** Statut tel qu'il doit être affiché : une réservation confirmée dont le créneau est passé est terminée. */
    public StatutReservation statutAffiche(Instant maintenant) {
        if (statut == StatutReservation.CONFIRMEE && !fin.isAfter(maintenant)) {
            return StatutReservation.TERMINEE;
        }
        return statut;
    }

    public UUID getId() {
        return id;
    }

    public UUID getSiteId() {
        return siteId;
    }

    public Espace getEspace() {
        return espace;
    }

    public UUID getUtilisateurId() {
        return utilisateurId;
    }

    public Instant getDebut() {
        return debut;
    }

    public Instant getFin() {
        return fin;
    }

    public StatutReservation getStatut() {
        return statut;
    }

    public Instant getCreeLe() {
        return creeLe;
    }

    public Instant getAnnuleeLe() {
        return annuleeLe;
    }
}
