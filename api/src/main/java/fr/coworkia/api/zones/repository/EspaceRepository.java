package fr.coworkia.api.zones.repository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import fr.coworkia.api.zones.domain.Espace;

public interface EspaceRepository extends JpaRepository<Espace, UUID> {

    /** Tous les postes d'un site, avec leur salle, dans l'ordre du plan. */
    @Query("""
            select e from Espace e join fetch e.zone z
            where e.siteId = :siteId
            order by z.planY, z.planX, e.numero
            """)
    List<Espace> findAllDuSite(UUID siteId);

    /**
     * Postes d'un site qui ont au moins une réservation confirmée chevauchant le créneau
     * [debut, fin[, et pour chacun si l'une d'elles est en cours à l'instant "maintenant".
     *
     * Requête native sur la table reservation : l'entité Reservation appartient au module
     * Réservations, le module Zones ne fait que lire l'occupation. Le filtre sur site_id et
     * le chevauchement s'appuient sur l'index GiST idx_reservation_site_creneau.
     */
    @Query(nativeQuery = true, value = """
            select r.espace_id as espaceId,
                   bool_or(r.debut <= :maintenant and r.fin > :maintenant) as enCours
            from reservation r
            where r.site_id = :siteId
              and r.statut = 'CONFIRMEE'
              and tstzrange(r.debut, r.fin, '[)') && tstzrange(:debut, :fin, '[)')
            group by r.espace_id
            """)
    List<PosteReserve> findPostesReserves(UUID siteId, Instant debut, Instant fin, Instant maintenant);

    /** Projection de findPostesReserves. */
    interface PosteReserve {
        UUID getEspaceId();

        boolean getEnCours();
    }
}
