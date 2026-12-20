package fr.coworkia.api.config;

import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.argon2.Argon2PasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

/**
 * Configuration de Spring Security.
 *
 * L'API est sans état : pas de session serveur, chaque requête porte un jeton JWT
 * dans l'en-tête Authorization. Le contrôle se fait à deux niveaux :
 *  - ici, par route (qui a le droit d'appeler quoi) ;
 *  - dans les services, avec @PreAuthorize et le contrôle de propriété
 *    (un membre ne peut agir que sur ses propres réservations).
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private static final String[] ROUTES_PUBLIQUES = {
            "/api/auth/login",
            "/api/auth/refresh",
            "/api/auth/logout",          // fonctionne avec le cookie, même si le jeton d'accès a expiré
            "/actuator/health",
            // Documentation de l'API (à désactiver en production)
            "/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**",
            // Poignée de main WebSocket : l'authentification se fait au CONNECT STOMP
            "/ws/**"
    };

    @Bean
    SecurityFilterChain api(HttpSecurity http,
                            JwtAuthenticationConverter jwtAuthenticationConverter,
                            ReponsesErreurSecurite reponsesErreur) throws Exception {
        return http
                // Pas de cookie de session donc pas de CSRF possible sur l'API.
                // Le seul cookie (refresh token) est en SameSite=Strict.
                .csrf(csrf -> csrf.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .cors(cors -> { })
                .httpBasic(basic -> basic.disable())
                .formLogin(form -> form.disable())
                .logout(logout -> logout.disable())
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers(ROUTES_PUBLIQUES).permitAll()
                        .requestMatchers("/api/occupation/**").hasAnyRole("GESTIONNAIRE", "ADMIN")
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")
                        .anyRequest().authenticated())
                .oauth2ResourceServer(oauth -> oauth
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter))
                        .authenticationEntryPoint(reponsesErreur)
                        .accessDeniedHandler(reponsesErreur))
                .exceptionHandling(e -> e
                        .authenticationEntryPoint(reponsesErreur)
                        .accessDeniedHandler(reponsesErreur))
                .headers(h -> h
                        // style-src 'unsafe-inline' et img-src data: : nécessaires à Swagger UI
                        .contentSecurityPolicy(csp -> csp.policyDirectives(
                                "default-src 'self'; frame-ancestors 'none'; "
                                + "style-src 'self' 'unsafe-inline'; img-src 'self' data:"))
                        .frameOptions(f -> f.deny())
                        .httpStrictTransportSecurity(hsts -> hsts
                                .includeSubDomains(true)
                                .maxAgeInSeconds(31_536_000)))
                .build();
    }

    /**
     * Argon2id avec les paramètres recommandés par Spring Security
     * (16 Mo de mémoire, 2 itérations). Ce sont les mêmes paramètres
     * que ceux utilisés pour les comptes du script V2__donnees_test.sql.
     */
    @Bean
    PasswordEncoder passwordEncoder() {
        return Argon2PasswordEncoder.defaultsForSpringSecurity_v5_8();
    }

    /**
     * CORS limité à l'origine du front. allowCredentials est nécessaire
     * pour que le navigateur envoie le cookie du refresh token.
     */
    @Bean
    CorsConfigurationSource corsConfigurationSource(
            @Value("${coworkia.cors.allowed-origin}") String origineAutorisee) {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(List.of(origineAutorisee));
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        config.setAllowCredentials(true);
        config.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", config);
        source.registerCorsConfiguration("/ws/**", config);
        return source;
    }
}
