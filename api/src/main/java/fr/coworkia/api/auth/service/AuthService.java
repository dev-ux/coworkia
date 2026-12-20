package fr.coworkia.api.auth.service;

import java.time.Instant;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import fr.coworkia.api.auth.domain.RefreshToken;
import fr.coworkia.api.auth.domain.Utilisateur;
import fr.coworkia.api.auth.repository.RefreshTokenRepository;
import fr.coworkia.api.auth.repository.UtilisateurRepository;
import fr.coworkia.api.config.JwtProperties;

/**
 * Connexion, rafraîchissement et déconnexion.
 *
 * Le refresh token est à usage unique : chaque appel à /refresh le révoque et en
 * délivre un nouveau (rotation). Si un jeton déjà révoqué est présenté, c'est qu'il
 * a probablement été volé : toutes les sessions de l'utilisateur sont alors fermées.
 */
@Service
public class AuthService {

    private static final Logger AUDIT = LoggerFactory.getLogger("audit");
    private static final String IDENTIFIANTS_INVALIDES = "E-mail ou mot de passe incorrect.";
    private static final String SESSION_EXPIREE = "Session expirée, veuillez vous reconnecter.";

    private final UtilisateurRepository utilisateurs;
    private final RefreshTokenRepository refreshTokens;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;
    private final JwtProperties proprietes;
    private final LimiteurTentatives limiteur;

    /**
     * Hachage calculé une fois au démarrage, comparé quand l'e-mail est inconnu :
     * la réponse prend alors autant de temps que pour un vrai compte, ce qui évite
     * de deviner les e-mails existants en mesurant le temps de réponse.
     */
    private final String hashFactice;

    public AuthService(UtilisateurRepository utilisateurs, RefreshTokenRepository refreshTokens,
                       PasswordEncoder passwordEncoder, TokenService tokenService, JwtProperties proprietes,
                       LimiteurTentatives limiteur) {
        this.utilisateurs = utilisateurs;
        this.refreshTokens = refreshTokens;
        this.passwordEncoder = passwordEncoder;
        this.tokenService = tokenService;
        this.proprietes = proprietes;
        this.limiteur = limiteur;
        this.hashFactice = passwordEncoder.encode("mot-de-passe-factice");
    }

    /** Résultat d'une authentification : utilisateur, jeton d'accès et refresh token en clair (pour le cookie). */
    public record Session(Utilisateur utilisateur, String jetonAcces, String jetonRafraichissement) {
    }

    /**
     * @param ip adresse du client, pour la limite de tentatives par IP
     * @throws TropDeTentativesException si trop d'échecs récents pour ce compte ou cette IP
     */
    @Transactional
    public Session connecter(String email, String motDePasse, String ip) {
        limiteur.reserver(email, ip);

        Optional<Utilisateur> trouve = utilisateurs.findByEmail(email.trim());
        String hash = trouve.map(Utilisateur::getMotDePasseHash).orElse(hashFactice);
        boolean motDePasseCorrect = passwordEncoder.matches(motDePasse, hash);

        if (trouve.isEmpty() || !motDePasseCorrect) {
            AUDIT.warn("connexion_echouee ip={}", ip);
            throw new AuthentificationException(IDENTIFIANTS_INVALIDES);
        }

        limiteur.reussite(email, ip);
        Utilisateur utilisateur = trouve.get();
        AUDIT.info("connexion_reussie utilisateur={}", utilisateur.getId());
        return ouvrirSession(utilisateur);
    }

    @Transactional(noRollbackFor = AuthentificationException.class)
    public Session rafraichir(String jetonRafraichissement) {
        RefreshToken jeton = trouver(jetonRafraichissement)
                .orElseThrow(() -> new AuthentificationException(SESSION_EXPIREE));
        Utilisateur utilisateur = jeton.getUtilisateur();

        if (jeton.isRevoque()) {
            // Rejeu d'un jeton déjà utilisé : on ferme toutes les sessions par précaution
            refreshTokens.revoquerTous(utilisateur.getId());
            AUDIT.warn("rejeu_refresh_token utilisateur={} sessions_revoquees", utilisateur.getId());
            throw new AuthentificationException(SESSION_EXPIREE);
        }
        if (!jeton.estValide()) {
            throw new AuthentificationException(SESSION_EXPIREE);
        }

        jeton.revoquer();
        return ouvrirSession(utilisateur);
    }

    @Transactional
    public void deconnecter(String jetonRafraichissement) {
        if (jetonRafraichissement == null || jetonRafraichissement.isBlank()) {
            return;
        }
        trouver(jetonRafraichissement).ifPresent(jeton -> {
            jeton.revoquer();
            AUDIT.info("deconnexion utilisateur={}", jeton.getUtilisateur().getId());
        });
    }

    public long dureeJetonAccesEnSecondes() {
        return tokenService.dureeJetonAccesEnSecondes();
    }

    private Session ouvrirSession(Utilisateur utilisateur) {
        String jetonRafraichissement = tokenService.genererJetonRafraichissement();
        refreshTokens.save(new RefreshToken(
                utilisateur,
                tokenService.empreinte(jetonRafraichissement),
                Instant.now().plus(proprietes.refreshTokenDuree())));
        return new Session(utilisateur, tokenService.genererJetonAcces(utilisateur), jetonRafraichissement);
    }

    private Optional<RefreshToken> trouver(String jetonRafraichissement) {
        if (jetonRafraichissement == null || jetonRafraichissement.isBlank()) {
            return Optional.empty();
        }
        return refreshTokens.findByTokenHash(tokenService.empreinte(jetonRafraichissement));
    }
}
