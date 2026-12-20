package fr.coworkia.api.reservations.service;

import java.time.Instant;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import fr.coworkia.api.reservations.repository.ReservationRepository;

/**
 * Tâche planifiée : passe au statut TERMINEE les réservations confirmées dont le créneau est fini.
 * En attendant son passage, ReservationDto affiche déjà TERMINEE (statut calculé).
 */
@Component
public class ClotureReservations {

    private static final Logger LOG = LoggerFactory.getLogger(ClotureReservations.class);

    private final ReservationRepository reservations;

    public ClotureReservations(ReservationRepository reservations) {
        this.reservations = reservations;
    }

    @Scheduled(cron = "${coworkia.occupation.cron:0 */15 * * * *}")
    @Transactional
    public void cloturerReservationsEchues() {
        int nb = reservations.terminerEchues(Instant.now());
        if (nb > 0) {
            LOG.info("{} réservation(s) passée(s) au statut TERMINEE", nb);
        }
    }
}
