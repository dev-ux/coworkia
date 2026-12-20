package fr.coworkia.api.reservations.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import fr.coworkia.api.reservations.domain.Reservation;

public interface ReservationRepository extends JpaRepository<Reservation, UUID> {

    @Query("""
            select r from Reservation r join fetch r.espace e join fetch e.zone
            where r.id = :id
            """)
    Optional<Reservation> findAvecEspace(UUID id);

    /** Le poste est-il déjà réservé sur une partie du créneau ? */
    @Query("""
            select count(r) > 0 from Reservation r
            where r.espace.id = :espaceId
              and r.statut = fr.coworkia.api.reservations.domain.StatutReservation.CONFIRMEE
              and r.debut < :fin and r.fin > :debut
            """)
    boolean posteDejaReserve(UUID espaceId, Instant debut, Instant fin);

    /** Réservation de l'utilisateur qui chevauche déjà le créneau, sur n'importe quel poste. */
    @Query("""
            select r from Reservation r join fetch r.espace
            where r.utilisateurId = :utilisateurId
              and r.statut = fr.coworkia.api.reservations.domain.StatutReservation.CONFIRMEE
              and r.debut < :fin and r.fin > :debut
            """)
    List<Reservation> findChevauchementsUtilisateur(UUID utilisateurId, Instant debut, Instant fin);

    /** Réservations confirmées à venir ou en cours, de la plus proche à la plus lointaine. */
    @Query("""
            select r from Reservation r join fetch r.espace e join fetch e.zone
            where r.utilisateurId = :utilisateurId
              and r.statut = fr.coworkia.api.reservations.domain.StatutReservation.CONFIRMEE
              and r.fin > :maintenant
            order by r.debut
            """)
    List<Reservation> findAVenir(UUID utilisateurId, Instant maintenant);

    /** Historique : réservations passées ou annulées, de la plus récente à la plus ancienne. */
    @Query("""
            select r from Reservation r join fetch r.espace e join fetch e.zone
            where r.utilisateurId = :utilisateurId
              and (r.fin <= :maintenant
                   or r.statut <> fr.coworkia.api.reservations.domain.StatutReservation.CONFIRMEE)
            order by r.debut desc
            """)
    List<Reservation> findHistorique(UUID utilisateurId, Instant maintenant, Limit limite);

    /** Clôture des réservations confirmées dont le créneau est terminé. */
    @Modifying
    @Query("""
            update Reservation r
            set r.statut = fr.coworkia.api.reservations.domain.StatutReservation.TERMINEE,
                r.version = r.version + 1
            where r.statut = fr.coworkia.api.reservations.domain.StatutReservation.CONFIRMEE
              and r.fin <= :maintenant
            """)
    int terminerEchues(Instant maintenant);
}
