package fr.coworkia.api.auth.dto;

import java.util.UUID;

import fr.coworkia.api.auth.domain.Role;
import fr.coworkia.api.auth.domain.Utilisateur;

/**
 * Réponse de connexion et de rafraîchissement.
 * Le refresh token n'y figure pas : il est envoyé uniquement en cookie HttpOnly.
 */
public record JetonReponse(
        String accessToken,
        String tokenType,
        long expiresIn,
        UtilisateurConnecte utilisateur) {

    public record UtilisateurConnecte(UUID id, String prenom, String nom, Role role, UUID siteId) {

        public static UtilisateurConnecte de(Utilisateur u) {
            return new UtilisateurConnecte(u.getId(), u.getPrenom(), u.getNom(), u.getRole(), u.getSiteId());
        }
    }
}
