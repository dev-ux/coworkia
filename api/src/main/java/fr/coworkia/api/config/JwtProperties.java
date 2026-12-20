package fr.coworkia.api.config;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.core.io.Resource;

/**
 * Paramètres des jetons, lus dans application.yml (préfixe coworkia.jwt).
 * Les clés sont des fichiers PEM hors du dépôt Git.
 */
@ConfigurationProperties(prefix = "coworkia.jwt")
public record JwtProperties(
        Resource privateKey,
        Resource publicKey,
        String issuer,
        String audience,
        Duration accessTokenDuree,
        Duration refreshTokenDuree) {
}
