package fr.coworkia.api.occupation.tempsreel;

import java.time.Instant;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import fr.coworkia.api.occupation.dto.MessageOccupation;
import fr.coworkia.api.reservations.evenement.ReservationModifiee;
import fr.coworkia.api.zones.evenement.PosteModifie;

/**
 * Diffuse les changements d'occupation à tous les écrans ouverts sur le site.
 *
 * Les écouteurs sont en phase AFTER_COMMIT : le message part seulement une fois
 * la transaction validée en base. Une réservation refusée par la contrainte
 * d'exclusion n'est donc jamais annoncée.
 */
@Component
public class DiffusionOccupation {

    private static final Logger LOG = LoggerFactory.getLogger(DiffusionOccupation.class);

    private final SimpMessagingTemplate messagerie;

    public DiffusionOccupation(SimpMessagingTemplate messagerie) {
        this.messagerie = messagerie;
    }

    public static String topic(UUID siteId) {
        return "/topic/sites/" + siteId + "/occupation";
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void reservationModifiee(ReservationModifiee e) {
        MessageOccupation.Type type = e.type() == ReservationModifiee.Type.CREEE
                ? MessageOccupation.Type.RESERVATION_CREEE
                : MessageOccupation.Type.RESERVATION_ANNULEE;
        envoyer(e.siteId(), new MessageOccupation(type, e.espaceId(), e.espaceCode(), e.zoneCode(),
                e.debut(), e.fin(), Instant.now()));
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void posteModifie(PosteModifie e) {
        MessageOccupation.Type type = e.actif() ? MessageOccupation.Type.POSTE_ACTIVE : MessageOccupation.Type.POSTE_DESACTIVE;
        envoyer(e.siteId(), new MessageOccupation(type, e.espaceId(), e.espaceCode(), e.zoneCode(),
                null, null, Instant.now()));
    }

    private void envoyer(UUID siteId, MessageOccupation message) {
        try {
            messagerie.convertAndSend(topic(siteId), message);
        } catch (RuntimeException ex) {
            // La réservation est déjà enregistrée : un échec de diffusion ne doit pas la remettre en cause.
            // Les écrans se resynchronisent au prochain chargement.
            LOG.warn("Diffusion temps réel impossible pour {} {}", message.type(), message.espaceCode(), ex);
        }
    }
}
