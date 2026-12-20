package fr.coworkia.api.common.securite;

import java.util.UUID;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

import fr.coworkia.api.auth.domain.Role;
import fr.coworkia.api.config.JwtConfig;

/**
 * Accès à l'utilisateur connecté, à partir du jeton JWT de la requête.
 * Évite de relire la base à chaque appel : l'identifiant, le rôle et le site
 * sont dans le jeton, qui est signé.
 */
@Component
public class UtilisateurCourant {

    public UUID id() {
        return UUID.fromString(jwt().getSubject());
    }

    public Role role() {
        return Role.valueOf(jwt().getClaimAsString(JwtConfig.CLAIM_ROLE));
    }

    public UUID siteId() {
        return UUID.fromString(jwt().getClaimAsString(JwtConfig.CLAIM_SITE));
    }

    /**
     * Vérifie que l'utilisateur a le droit de consulter ce site.
     * Un membre ou un gestionnaire ne voit que son site ; l'administrateur voit tous les sites.
     * Prépare le déploiement sur les 18 sites sans changer les contrôleurs.
     */
    public void verifierAccesSite(UUID siteId) {
        if (role() != Role.ADMIN && !siteId.equals(siteId())) {
            throw new AccessDeniedException("Site non autorisé");
        }
    }

    private static Jwt jwt() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof Jwt jwt) {
            return jwt;
        }
        throw new AccessDeniedException("Aucun utilisateur authentifié");
    }
}
