package fr.coworkia.api.auth.service;

import java.time.Duration;

/** Trop d'échecs de connexion récents : la requête est refusée avec un 429. */
public class TropDeTentativesException extends RuntimeException {

    private final Duration attente;

    public TropDeTentativesException(Duration attente) {
        super("Trop de tentatives de connexion. Réessayez dans " + minutes(attente) + ".");
        this.attente = attente;
    }

    public Duration getAttente() {
        return attente;
    }

    private static String minutes(Duration attente) {
        long min = Math.max(1, (attente.toSeconds() + 59) / 60);
        return min == 1 ? "1 minute" : min + " minutes";
    }
}
