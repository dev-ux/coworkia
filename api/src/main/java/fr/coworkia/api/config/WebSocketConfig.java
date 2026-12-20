package fr.coworkia.api.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

import fr.coworkia.api.occupation.tempsreel.AuthentificationStomp;

/**
 * Temps réel : STOMP sur WebSocket, avec repli SockJS si un proxy bloque WebSocket.
 *
 * - Point de connexion : /ws (SockJS) ou /ws/websocket (WebSocket natif).
 * - Le client s'abonne à /topic/sites/{siteId}/occupation et reçoit chaque changement.
 * - Le broker est celui intégré à Spring (un seul serveur au MVP). Au-delà de quelques
 *   milliers de connexions, il sera remplacé par un relais RabbitMQ sans changer le front.
 */
@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    private final AuthentificationStomp authentificationStomp;
    private final String origineAutorisee;

    public WebSocketConfig(AuthentificationStomp authentificationStomp,
                           @Value("${coworkia.cors.allowed-origin}") String origineAutorisee) {
        this.authentificationStomp = authentificationStomp;
        this.origineAutorisee = origineAutorisee;
    }

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        registry.addEndpoint("/ws")
                .setAllowedOrigins(origineAutorisee)
                .withSockJS();
    }

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        registry.enableSimpleBroker("/topic");
    }

    @Override
    public void configureClientInboundChannel(ChannelRegistration registration) {
        registration.interceptors(authentificationStomp);
    }
}
