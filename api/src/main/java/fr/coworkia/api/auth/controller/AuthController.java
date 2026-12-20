package fr.coworkia.api.auth.controller;

import java.time.Duration;

import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import fr.coworkia.api.auth.dto.ConnexionRequete;
import fr.coworkia.api.auth.dto.JetonReponse;
import fr.coworkia.api.auth.service.AuthService;
import fr.coworkia.api.config.JwtProperties;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Authentification")
public class AuthController {

    static final String COOKIE_REFRESH = "coworkia_refresh";
    /** Le cookie n'est envoyé par le navigateur que sur /api/auth/** (refresh et logout). */
    private static final String CHEMIN_COOKIE = "/api/auth";

    private final AuthService authService;
    private final JwtProperties proprietes;

    public AuthController(AuthService authService, JwtProperties proprietes) {
        this.authService = authService;
        this.proprietes = proprietes;
    }

    @PostMapping("/login")
    @Operation(summary = "Connexion par e-mail et mot de passe",
               description = "Renvoie un jeton d'accès (15 min) et pose le refresh token en cookie HttpOnly. "
                       + "Après 5 échecs pour un même compte en 15 min, répond 429 avec l'en-tête Retry-After.")
    public ResponseEntity<JetonReponse> login(@Valid @RequestBody ConnexionRequete requete,
                                              HttpServletRequest http) {
        // Derrière le reverse proxy, getRemoteAddr() renvoie l'IP du client à condition
        // d'activer server.forward-headers-strategy (voir README, section Sécurité).
        return reponse(authService.connecter(requete.email(), requete.motDePasse(), http.getRemoteAddr()));
    }

    @PostMapping("/refresh")
    @Operation(summary = "Renouvelle le jeton d'accès à partir du cookie refresh (rotation)")
    public ResponseEntity<JetonReponse> refresh(
            @CookieValue(name = COOKIE_REFRESH, required = false) String jetonRafraichissement) {
        return reponse(authService.rafraichir(jetonRafraichissement));
    }

    @PostMapping("/logout")
    @Operation(summary = "Déconnexion : révoque le refresh token et supprime le cookie")
    public ResponseEntity<Void> logout(
            @CookieValue(name = COOKIE_REFRESH, required = false) String jetonRafraichissement) {
        authService.deconnecter(jetonRafraichissement);
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, cookie("", Duration.ZERO).toString())
                .build();
    }

    private ResponseEntity<JetonReponse> reponse(AuthService.Session session) {
        JetonReponse corps = new JetonReponse(
                session.jetonAcces(),
                "Bearer",
                authService.dureeJetonAccesEnSecondes(),
                JetonReponse.UtilisateurConnecte.de(session.utilisateur()));
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE,
                        cookie(session.jetonRafraichissement(), proprietes.refreshTokenDuree()).toString())
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .body(corps);
    }

    /** HttpOnly : inaccessible au JavaScript (XSS) ; SameSite=Strict : jamais envoyé depuis un autre site (CSRF). */
    private static ResponseCookie cookie(String valeur, Duration duree) {
        return ResponseCookie.from(COOKIE_REFRESH, valeur)
                .httpOnly(true)
                .secure(true)
                .sameSite("Strict")
                .path(CHEMIN_COOKIE)
                .maxAge(duree)
                .build();
    }
}
