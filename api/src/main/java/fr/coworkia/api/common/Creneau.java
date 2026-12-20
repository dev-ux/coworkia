package fr.coworkia.api.common;

import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;

/**
 * Plage horaire [debut, fin[ : la fin est exclue, donc 9h-12h et 12h-14h ne se chevauchent pas
 * (même convention que la contrainte d'exclusion en base).
 */
public record Creneau(Instant debut, Instant fin) {

    /** Durée maximale d'une consultation : une journée. */
    private static final Duration DUREE_MAX_CONSULTATION = Duration.ofHours(24);

    public Creneau {
        if (!fin.isAfter(debut)) {
            throw new RequeteInvalideException("La fin du créneau doit être après le début.");
        }
    }

    /**
     * Créneau de consultation à partir des paramètres de la requête.
     * Sans paramètre : l'instant présent (état du site "en direct").
     */
    public static Creneau pourConsultation(OffsetDateTime debut, OffsetDateTime fin) {
        if (debut == null && fin == null) {
            Instant maintenant = Instant.now();
            return new Creneau(maintenant, maintenant.plusSeconds(1));
        }
        if (debut == null || fin == null) {
            throw new RequeteInvalideException(
                    "Indiquez à la fois le début et la fin du créneau (paramètres debut et fin), ou aucun des deux.");
        }
        Creneau creneau = new Creneau(debut.toInstant(), fin.toInstant());
        if (Duration.between(creneau.debut(), creneau.fin()).compareTo(DUREE_MAX_CONSULTATION) > 0) {
            throw new RequeteInvalideException("Le créneau consulté ne peut pas dépasser 24 heures.");
        }
        return creneau;
    }
}
