package fr.coworkia.api.auth.domain;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * Jeton de rafraîchissement. Seule son empreinte SHA-256 est stockée :
 * une fuite de la base ne permet pas de réutiliser les jetons.
 */
@Entity
@Table(name = "refresh_token")
public class RefreshToken {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "utilisateur_id", nullable = false)
    private Utilisateur utilisateur;

    @Column(name = "token_hash", nullable = false, unique = true, length = 64)
    private String tokenHash;

    @Column(name = "expire_le", nullable = false)
    private Instant expireLe;

    @Column(nullable = false)
    private boolean revoque;

    @Column(name = "cree_le", nullable = false, updatable = false)
    private Instant creeLe = Instant.now();

    protected RefreshToken() {
        // pour JPA
    }

    public RefreshToken(Utilisateur utilisateur, String tokenHash, Instant expireLe) {
        this.utilisateur = utilisateur;
        this.tokenHash = tokenHash;
        this.expireLe = expireLe;
    }

    public boolean estValide() {
        return !revoque && Instant.now().isBefore(expireLe);
    }

    public void revoquer() {
        this.revoque = true;
    }

    public UUID getId() {
        return id;
    }

    public Utilisateur getUtilisateur() {
        return utilisateur;
    }

    public boolean isRevoque() {
        return revoque;
    }

    public Instant getExpireLe() {
        return expireLe;
    }
}
