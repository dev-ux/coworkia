package fr.coworkia.api.config;

import java.io.IOException;
import java.io.InputStream;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.util.List;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;
import org.springframework.security.converter.RsaKeyConverters;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;

import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;

/**
 * Signature et vérification des jetons d'accès (JWT signé RS256).
 * L'API signe avec la clé privée et vérifie avec la clé publique :
 * la clé publique pourra être partagée plus tard avec d'autres services.
 */
@Configuration
public class JwtConfig {

    /** Nom du claim qui porte le rôle (MEMBRE, GESTIONNAIRE, ADMIN). */
    public static final String CLAIM_ROLE = "role";
    /** Nom du claim qui porte l'identifiant du site de rattachement. */
    public static final String CLAIM_SITE = "site";

    private static final String KEY_ID = "coworkia-api";

    private final RSAPublicKey publicKey;
    private final RSAPrivateKey privateKey;
    private final JwtProperties proprietes;

    public JwtConfig(JwtProperties proprietes) {
        this.proprietes = proprietes;
        this.publicKey = lireCle(proprietes.publicKey(), RsaKeyConverters.x509()::convert);
        this.privateKey = lireCle(proprietes.privateKey(), RsaKeyConverters.pkcs8()::convert);
    }

    @Bean
    JwtEncoder jwtEncoder() {
        RSAKey cle = new RSAKey.Builder(publicKey)
                .privateKey(privateKey)
                .keyID(KEY_ID)
                .build();
        return new NimbusJwtEncoder(new ImmutableJWKSet<>(new JWKSet(cle)));
    }

    @Bean
    JwtDecoder jwtDecoder() {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withPublicKey(publicKey)
                .signatureAlgorithm(SignatureAlgorithm.RS256)
                .build();

        // exp / nbf (validateurs par défaut) + émetteur + audience
        OAuth2TokenValidator<Jwt> audience = new JwtClaimValidator<List<String>>(
                "aud", aud -> aud != null && aud.contains(proprietes.audience()));
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                JwtValidators.createDefaultWithIssuer(proprietes.issuer()),
                audience));
        return decoder;
    }

    /**
     * Transforme le claim "role" du jeton en autorité Spring Security (ROLE_MEMBRE, ...)
     * pour pouvoir utiliser hasRole() et @PreAuthorize.
     */
    @Bean
    JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtGrantedAuthoritiesConverter roles = new JwtGrantedAuthoritiesConverter();
        roles.setAuthoritiesClaimName(CLAIM_ROLE);
        roles.setAuthorityPrefix("ROLE_");

        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(roles);
        return converter;
    }

    private static <T> T lireCle(Resource fichier, java.util.function.Function<InputStream, T> conversion) {
        try (InputStream in = fichier.getInputStream()) {
            return conversion.apply(in);
        } catch (IOException e) {
            throw new IllegalStateException(
                    "Clé JWT introuvable : " + fichier + " (voir README, section 4.3)", e);
        }
    }
}
