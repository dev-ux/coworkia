package fr.coworkia.api.occupation.repository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import fr.coworkia.api.occupation.domain.OccupationSnapshot;

public interface OccupationSnapshotRepository extends JpaRepository<OccupationSnapshot, UUID> {

    /**
     * Calcule et enregistre, en une seule requête, le relevé de chaque salle du site à l'instant donné :
     * postes actifs, et parmi eux ceux qui ont une réservation en cours.
     * Même calcul que celui du script V2__donnees_test.sql, pour que l'historique reste homogène.
     *
     * ON CONFLICT DO NOTHING : si deux instances de l'API font le relevé au même moment,
     * la contrainte unique (zone_id, horodatage) n'en garde qu'un.
     *
     * @return le nombre de relevés enregistrés (0 si déjà fait)
     */
    @Modifying
    @Query(nativeQuery = true, value = """
            insert into occupation_snapshot (site_id, zone_id, horodatage, nb_occupes, nb_total, taux)
            select z.site_id,
                   z.id,
                   :instant,
                   count(distinct r.espace_id),
                   count(distinct e.id),
                   round(100.0 * count(distinct r.espace_id) / count(distinct e.id), 2)
            from zone z
            join espace e           on e.zone_id = z.id and e.actif
            left join reservation r on r.espace_id = e.id
                                   and r.statut in ('CONFIRMEE', 'TERMINEE')
                                   and r.debut <= :instant
                                   and r.fin   >  :instant
            where z.site_id = :siteId
            group by z.site_id, z.id
            on conflict (zone_id, horodatage) do nothing
            """)
    int enregistrerReleve(UUID siteId, Instant instant);

    /**
     * Relevés agrégés par salle et par tranche (heure ou jour, en heure locale du site).
     * On renvoie les sommes plutôt qu'une moyenne de taux : le taux de l'ensemble du site
     * se calcule ensuite correctement (somme des occupés / somme des postes), même si
     * les salles n'ont pas la même taille.
     *
     * @param granularite "hour" ou "day" (valeur contrôlée par l'énumération Periode)
     */
    @Query(nativeQuery = true, value = """
            select z.code                                                         as zoneCode,
                   z.nom                                                          as zoneNom,
                   to_char(date_trunc(:granularite, s.horodatage at time zone :fuseau),
                           'YYYY-MM-DD"T"HH24:MI')                                as tranche,
                   sum(s.nb_occupes)                                              as occupes,
                   sum(s.nb_total)                                                as total,
                   max(s.taux)                                                    as tauxMax
            from occupation_snapshot s
            join zone z on z.id = s.zone_id
            where s.site_id = :siteId
              and s.horodatage >= :du
              and s.horodatage <  :au
            group by z.code, z.nom, z.plan_y, z.plan_x, tranche
            order by z.plan_y, z.plan_x, tranche
            """)
    List<TrancheSalle> agreger(UUID siteId, Instant du, Instant au, String granularite, String fuseau);

    /** Projection de agreger(). */
    interface TrancheSalle {
        String getZoneCode();

        String getZoneNom();

        String getTranche();

        Number getOccupes();

        Number getTotal();

        Number getTauxMax();
    }
}
