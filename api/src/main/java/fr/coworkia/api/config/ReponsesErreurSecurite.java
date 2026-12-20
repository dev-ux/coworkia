package fr.coworkia.api.config;

import java.io.IOException;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.server.resource.web.BearerTokenAuthenticationEntryPoint;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Réponses 401 et 403 au format JSON (RFC 9457, comme le reste de l'API),
 * pour que le front puisse les traiter comme n'importe quelle autre erreur.
 * Le message reste volontairement générique : on n'indique jamais pourquoi
 * un jeton a été refusé.
 */
@Component
public class ReponsesErreurSecurite implements AuthenticationEntryPoint, AccessDeniedHandler {

    // Ajoute l'en-tête WWW-Authenticate: Bearer ... exigé par la RFC 6750
    private final BearerTokenAuthenticationEntryPoint bearer = new BearerTokenAuthenticationEntryPoint();

    @Override
    public void commence(HttpServletRequest requete, HttpServletResponse reponse,
                         AuthenticationException exception) throws IOException {
        bearer.commence(requete, reponse, exception);
        ecrire(reponse, HttpStatus.UNAUTHORIZED, "Authentification requise ou jeton invalide.", requete);
    }

    @Override
    public void handle(HttpServletRequest requete, HttpServletResponse reponse,
                       AccessDeniedException exception) throws IOException {
        ecrire(reponse, HttpStatus.FORBIDDEN, "Vous n'avez pas les droits pour cette action.", requete);
    }

    private static void ecrire(HttpServletResponse reponse, HttpStatus statut, String detail,
                               HttpServletRequest requete) throws IOException {
        reponse.setStatus(statut.value());
        reponse.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        reponse.setCharacterEncoding("UTF-8");
        // Pas de donnée utilisateur dans le corps, à part le chemin : pas besoin d'échappement complexe
        reponse.getWriter().write("""
                {"status":%d,"title":"%s","detail":"%s","instance":"%s"}"""
                .formatted(statut.value(), statut.getReasonPhrase(), detail,
                        requete.getRequestURI().replace("\"", "")));
    }
}
