package fr.coworkia.api.occupation.service;

import java.time.LocalDate;

/**
 * Périodes d'historique proposées au gestionnaire.
 * La date de référence est le dernier jour inclus.
 */
public enum Periode {
    /** La journée, heure par heure. */
    JOUR(1, "hour"),
    /** Les 7 derniers jours, jour par jour. */
    SEMAINE(7, "day"),
    /** Les 30 derniers jours, jour par jour. */
    MOIS(30, "day");

    private final int nbJours;
    private final String granularite;

    Periode(int nbJours, String granularite) {
        this.nbJours = nbJours;
        this.granularite = granularite;
    }

    public LocalDate premierJour(LocalDate dernierJour) {
        return dernierJour.minusDays(nbJours - 1L);
    }

    /** Unité de date_trunc() PostgreSQL : "hour" ou "day". */
    public String granularite() {
        return granularite;
    }
}
