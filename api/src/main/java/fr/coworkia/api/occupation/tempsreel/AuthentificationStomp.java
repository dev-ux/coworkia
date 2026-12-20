package fr.coworkia.api.occupation.tempsreel;

import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessageDeliveryException;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.stereotype.Component;

import fr.coworkia.api.config.JwtConfig;

/**
 * Sécurité du canal temps réel.
 *
 * La poignée de main HTTP de /ws est publique (un navigateur ne peut pas y ajouter
 * d'en-tête Authorization). L'authentification se fait donc à la trame STOMP CONNECT,
 * avec le même jeton JWT que l'API REST, vérifié par le même JwtDecoder.
 *
 * Ensuite :
 *  - SUBSCRIBE : seulement /topic/sites/{siteId}/occupation, et seulement pour son site
 *    (l'administrateur peut suivre tous les sites) ;
 *  - SEND : ignoré, le canal est en lecture seule pour les clients. La trame est
 *    simplement abandonnée (et non rejetée) pour ne pas remplir les logs en ERROR.
 */
@Component
public class AuthentificationStomp implements ChannelInterceptor {

    private static final Logger LOG = LoggerFactory.getLogger(AuthentificationStomp.class);
    private static final Pattern TOPIC_OCCUPATION = Pattern.compile("^/topic/sites/([0-9a-f-]{36})/occupation$");

    private final JwtDecoder jwtDecoder;
    private final JwtAuthenticationConverter jwtAuthenticationConverter;

    public AuthentificationStomp(JwtDecoder jwtDecoder, JwtAuthenticationConverter jwtAuthenticationConverter) {
        this.jwtDecoder = jwtDecoder;
        this.jwtAuthenticationConverter = jwtAuthenticationConverter;
    }

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (accessor == null || accessor.getCommand() == null) {
            return message;
        }
        switch (accessor.getCommand()) {
            case CONNECT -> accessor.setUser(authentifier(accessor));
            case SUBSCRIBE -> verifierAbonnement(accessor);
            case SEND -> {
                LOG.debug("Trame SEND ignorée (canal en lecture seule)");
                return null;
            }
            default -> {
                // DISCONNECT, UNSUBSCRIBE, ACK... : rien à vérifier
            }
        }
        return message;
    }

    private AbstractAuthenticationToken authentifier(StompHeaderAccessor accessor) {
        String entete = accessor.getFirstNativeHeader("Authorization");
        if (entete == null || !entete.startsWith("Bearer ")) {
            throw new MessageDeliveryException("Jeton absent");
        }
        try {
            Jwt jwt = jwtDecoder.decode(entete.substring("Bearer ".length()));
            return jwtAuthenticationConverter.convert(jwt);
        } catch (JwtException e) {
            LOG.debug("Connexion STOMP refusée : jeton invalide");
            throw new MessageDeliveryException("Jeton invalide ou expiré");
        }
    }

    private static void verifierAbonnement(StompHeaderAccessor accessor) {
        if (!(accessor.getUser() instanceof AbstractAuthenticationToken auth) || !(auth.getPrincipal() instanceof Jwt jwt)) {
            throw new MessageDeliveryException("Connexion non authentifiée");
        }
        String destination = accessor.getDestination();
        Matcher m = destination == null ? null : TOPIC_OCCUPATION.matcher(destination);
        if (m == null || !m.matches()) {
            throw new MessageDeliveryException("Destination non autorisée");
        }
        boolean admin = "ADMIN".equals(jwt.getClaimAsString(JwtConfig.CLAIM_ROLE));
        UUID siteDemande = UUID.fromString(m.group(1));
        if (!admin && !siteDemande.toString().equals(jwt.getClaimAsString(JwtConfig.CLAIM_SITE))) {
            throw new MessageDeliveryException("Site non autorisé");
        }
    }
}
