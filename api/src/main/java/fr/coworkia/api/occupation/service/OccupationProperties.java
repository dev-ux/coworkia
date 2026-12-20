package fr.coworkia.api.occupation.service;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.Set;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Paramètres du suivi d'occupation (préfixe coworkia.occupation).
 * Les relevés ne sont pris que pendant les heures d'ouverture : un relevé à 3 h du matin
 * ferait baisser artificiellement les taux moyens.
 *
 * @param cron        fréquence des relevés (par défaut toutes les 15 min)
 * @param ouverture   heure locale du premier relevé de la journée
 * @param fermeture   heure locale du dernier relevé de la journée
 * @param joursOuvres jours où le site est ouvert
 */
@ConfigurationProperties(prefix = "coworkia.occupation")
public record OccupationProperties(
        @DefaultValue("0 */15 * * * *") String cron,
        @DefaultValue("08:00") LocalTime ouverture,
        @DefaultValue("20:00") LocalTime fermeture,
        @DefaultValue({"MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY"}) Set<DayOfWeek> joursOuvres) {

    public boolean estOuvert(DayOfWeek jour, LocalTime heure) {
        return joursOuvres.contains(jour) && !heure.isBefore(ouverture) && !heure.isAfter(fermeture);
    }
}
