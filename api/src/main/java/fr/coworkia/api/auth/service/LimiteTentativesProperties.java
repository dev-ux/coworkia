package fr.coworkia.api.auth.service;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Limites de tentatives de connexion (préfixe coworkia.auth.limite).
 *
 * @param parCompte échecs autorisés pour un même e-mail sur la fenêtre
 * @param parIp     échecs autorisés depuis une même adresse IP sur la fenêtre.
 *                  Plus haut que parCompte : tous les membres présents sur le site
 *                  sortent par la même adresse IP publique, il ne faut pas que
 *                  quelques fautes de frappe bloquent tout le coworking.
 * @param fenetre   durée au bout de laquelle les essais sont entièrement rechargés
 */
@ConfigurationProperties(prefix = "coworkia.auth.limite")
public record LimiteTentativesProperties(
        @DefaultValue("5") int parCompte,
        @DefaultValue("20") int parIp,
        @DefaultValue("15m") Duration fenetre) {
}
