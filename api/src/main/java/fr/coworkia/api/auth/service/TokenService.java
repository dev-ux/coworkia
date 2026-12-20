package fr.coworkia.api.auth.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;

import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import fr.coworkia.api.auth.domain.Utilisateur;
import fr.coworkia.api.config.JwtConfig;
import fr.coworkia.api.config.JwtProperties;

/**
 * Fabrication des jetons.
 * - jeton d'accès : JWT signé RS256, court (15 min), contient l'identifiant, le rôle et le site ;
 * - jeton de rafraîchissement : valeur aléatoire opaque, dont on ne stocke que l'empreinte.
 */
@Service
public class TokenService {

    private static final SecureRandom ALEATOIRE = new SecureRandom();

    private final JwtEncoder encoder;
    private final JwtProperties proprietes;

    public TokenService(JwtEncoder encoder, JwtProperties proprietes) {
        this.encoder = encoder;
        this.proprietes = proprietes;
    }

    public String genererJetonAcces(Utilisateur utilisateur) {
        Instant maintenant = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(proprietes.issuer())
                .audience(List.of(proprietes.audience()))
                .subject(utilisateur.getId().toString())
                .issuedAt(maintenant)
                .expiresAt(maintenant.plus(proprietes.accessTokenDuree()))
                .claim(JwtConfig.CLAIM_ROLE, utilisateur.getRole().name())
                .claim(JwtConfig.CLAIM_SITE, utilisateur.getSiteId().toString())
                .build();
        JwsHeader entete = JwsHeader.with(SignatureAlgorithm.RS256).build();
        return encoder.encode(JwtEncoderParameters.from(entete, claims)).getTokenValue();
    }

    public long dureeJetonAccesEnSecondes() {
        return proprietes.accessTokenDuree().toSeconds();
    }

    /** 256 bits aléatoires encodés en Base64 URL (sans padding). */
    public String genererJetonRafraichissement() {
        byte[] octets = new byte[32];
        ALEATOIRE.nextBytes(octets);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(octets);
    }

    /** Empreinte SHA-256 en hexadécimal, celle qui est stockée en base. */
    public String empreinte(String jeton) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(jeton.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 indisponible", e);
        }
    }
}
