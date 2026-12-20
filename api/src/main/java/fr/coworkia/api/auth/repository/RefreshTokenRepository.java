package fr.coworkia.api.auth.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import fr.coworkia.api.auth.domain.RefreshToken;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, UUID> {

    @Query("select t from RefreshToken t join fetch t.utilisateur where t.tokenHash = :tokenHash")
    Optional<RefreshToken> findByTokenHash(String tokenHash);

    /** Révoque toutes les sessions d'un utilisateur (utilisé en cas de rejeu détecté). */
    @Modifying
    @Query("update RefreshToken t set t.revoque = true where t.utilisateur.id = :utilisateurId and t.revoque = false")
    int revoquerTous(UUID utilisateurId);
}
