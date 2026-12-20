package fr.coworkia.api.occupation.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import fr.coworkia.api.occupation.service.Periode;

/**
 * Historique d'occupation sur une période, prêt à afficher en graphique
 * et sous forme de tableau de données (alternative accessible au graphique).
 *
 * Les dates sont en heure locale du site. Seules les tranches où le site était
 * ouvert apparaissent (pas de points le week-end, par exemple).
 *
 * @param site   taux de l'ensemble du site, tranche par tranche
 * @param salles une série par salle, dans l'ordre du plan
 */
public record HistoriqueDto(
        Periode periode,
        LocalDate du,
        LocalDate au,
        String granularite,
        List<Point> site,
        List<Serie> salles) {

    /**
     * @param tauxMoyen moyenne des relevés de la tranche (en %)
     * @param tauxMax   relevé le plus haut de la tranche (en %), null pour le site entier
     */
    public record Point(LocalDateTime debut, double tauxMoyen, Double tauxMax) {
    }

    public record Serie(String code, String nom, List<Point> points) {
    }
}
