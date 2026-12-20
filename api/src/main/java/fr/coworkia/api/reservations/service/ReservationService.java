package fr.coworkia.api.reservations.service;

import java.sql.SQLException;
import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Limit;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import fr.coworkia.api.auth.domain.Role;
import fr.coworkia.api.common.ConflitException;
import fr.coworkia.api.common.Creneau;
import fr.coworkia.api.common.RequeteInvalideException;
import fr.coworkia.api.common.RessourceIntrouvableException;
import fr.coworkia.api.common.securite.UtilisateurCourant;
import fr.coworkia.api.reservations.domain.Reservation;
import fr.coworkia.api.reservations.dto.PosteAlternatif;
import fr.coworkia.api.reservations.dto.ReservationDto;
import fr.coworkia.api.reservations.dto.ReservationRequete;
import fr.coworkia.api.reservations.evenement.ReservationModifiee;
import fr.coworkia.api.reservations.repository.ReservationRepository;
import fr.coworkia.api.zones.domain.Espace;
import fr.coworkia.api.zones.dto.EspaceDto;
import fr.coworkia.api.zones.repository.EspaceRepository;
import fr.coworkia.api.zones.service.ZoneService;

/**
 * Réserver, annuler, consulter ses réservations.
 *
 * Règles appliquées à une nouvelle réservation :
 *  - créneau cohérent, de 10 heures au plus, qui ne commence pas dans le passé ;
 *  - poste existant, actif, sur le site de l'utilisateur ;
 *  - poste libre sur tout le créneau : vérifié ici pour donner un message clair,
 *    puis garanti par la contrainte d'exclusion de PostgreSQL, qui tranche si deux
 *    membres valident au même moment ;
 *  - un membre n'occupe qu'un poste à la fois.
 */
@Service
public class ReservationService {

    private static final Logger AUDIT = LoggerFactory.getLogger("audit");

    static final Duration DUREE_MAX = Duration.ofHours(10);
    /** Marge pour un créneau qui commence "maintenant" (horloges légèrement décalées). */
    private static final Duration TOLERANCE_PASSE = Duration.ofMinutes(1);
    private static final int NB_ALTERNATIVES = 5;
    private static final int TAILLE_HISTORIQUE = 50;
    private static final String SQLSTATE_EXCLUSION = "23P01";

    private final ReservationRepository reservations;
    private final EspaceRepository espaces;
    private final ZoneService zoneService;
    private final UtilisateurCourant utilisateurCourant;
    private final ApplicationEventPublisher evenements;

    public ReservationService(ReservationRepository reservations, EspaceRepository espaces,
                              ZoneService zoneService, UtilisateurCourant utilisateurCourant,
                              ApplicationEventPublisher evenements) {
        this.reservations = reservations;
        this.espaces = espaces;
        this.zoneService = zoneService;
        this.utilisateurCourant = utilisateurCourant;
        this.evenements = evenements;
    }

    @PreAuthorize("hasRole('MEMBRE')")
    @Transactional
    public ReservationDto reserver(ReservationRequete requete) {
        Instant maintenant = Instant.now();
        Creneau creneau = creneauDeReservation(requete, maintenant);

        Espace espace = espaces.findById(requete.espaceId())
                .orElseThrow(() -> new RessourceIntrouvableException("Poste introuvable."));
        utilisateurCourant.verifierAccesSite(espace.getSiteId());
        if (!espace.isActif()) {
            throw new ConflitException("Le poste " + espace.getCode()
                    + " est temporairement indisponible. Choisissez un autre poste.");
        }

        UUID utilisateurId = utilisateurCourant.id();
        reservations.findChevauchementsUtilisateur(utilisateurId, creneau.debut(), creneau.fin())
                .stream().findFirst().ifPresent(existante -> {
                    throw new ConflitException("Vous avez déjà réservé le poste " + existante.getEspace().getCode()
                            + " sur une partie de ce créneau. Annulez-la ou choisissez un autre horaire.");
                });

        if (reservations.posteDejaReserve(espace.getId(), creneau.debut(), creneau.fin())) {
            throw conflit(espace, creneau);
        }

        Reservation reservation;
        try {
            reservation = reservations.saveAndFlush(
                    new Reservation(espace, utilisateurId, creneau.debut(), creneau.fin()));
        } catch (DataIntegrityViolationException e) {
            // Un autre membre a validé le même poste entre notre vérification et l'insertion
            if (estChevauchement(e)) {
                throw conflit(espace, creneau);
            }
            throw e;
        }

        AUDIT.info("reservation_creee reservation={} poste={} utilisateur={}",
                reservation.getId(), espace.getCode(), utilisateurId);
        evenements.publishEvent(evenement(ReservationModifiee.Type.CREEE, reservation));
        return ReservationDto.de(reservation, maintenant);
    }

    /**
     * Annulation par le membre qui a réservé, ou par un gestionnaire / administrateur du site.
     * Le poste redevient immédiatement disponible pour tous.
     */
    @Transactional
    public ReservationDto annuler(UUID reservationId) {
        Instant maintenant = Instant.now();
        Reservation reservation = reservations.findAvecEspace(reservationId)
                .orElseThrow(() -> new RessourceIntrouvableException("Réservation introuvable."));
        verifierDroitAnnulation(reservation);

        if (!reservation.estAnnulable(maintenant)) {
            throw new ConflitException("Cette réservation est déjà annulée ou terminée.");
        }
        reservation.annuler(maintenant);

        AUDIT.info("reservation_annulee reservation={} poste={} par={}",
                reservation.getId(), reservation.getEspace().getCode(), utilisateurCourant.id());
        evenements.publishEvent(evenement(ReservationModifiee.Type.ANNULEE, reservation));
        return ReservationDto.de(reservation, maintenant);
    }

    @PreAuthorize("hasRole('MEMBRE')")
    @Transactional(readOnly = true)
    public List<ReservationDto> mesReservations(boolean historique) {
        Instant maintenant = Instant.now();
        UUID moi = utilisateurCourant.id();
        List<Reservation> trouvees = historique
                ? reservations.findHistorique(moi, maintenant, Limit.of(TAILLE_HISTORIQUE))
                : reservations.findAVenir(moi, maintenant);
        return trouvees.stream().map(r -> ReservationDto.de(r, maintenant)).toList();
    }

    /**
     * Postes libres à proposer quand le poste demandé est pris :
     * d'abord dans la même salle, puis ailleurs sur le site. PMR en tête si le poste demandé l'était.
     */
    @Transactional(readOnly = true)
    public List<PosteAlternatif> alternatives(ConflitReservationException conflit) {
        List<EspaceDto> libres = zoneService.espaces(conflit.getSiteId(), conflit.getCreneau(), false, true);
        EspaceDto demande = zoneService.etatsDesPostes(conflit.getSiteId(), conflit.getCreneau()).stream()
                .filter(e -> e.id().equals(conflit.getEspaceId()))
                .findFirst()
                .orElseThrow();
        return libres.stream()
                .sorted(Comparator
                        .comparing((EspaceDto e) -> !e.zoneCode().equals(demande.zoneCode()))
                        .thenComparing(e -> demande.accessiblePmr() && !e.accessiblePmr()))
                .limit(NB_ALTERNATIVES)
                .map(e -> new PosteAlternatif(e.id(), e.code(), e.zoneNom(), e.accessiblePmr()))
                .toList();
    }

    private static Creneau creneauDeReservation(ReservationRequete requete, Instant maintenant) {
        Creneau creneau = new Creneau(requete.debut().toInstant(), requete.fin().toInstant());
        if (creneau.debut().isBefore(maintenant.minus(TOLERANCE_PASSE))) {
            throw new RequeteInvalideException("Le créneau commence dans le passé. Choisissez une heure à venir.");
        }
        if (Duration.between(creneau.debut(), creneau.fin()).compareTo(DUREE_MAX) > 0) {
            throw new RequeteInvalideException("Une réservation ne peut pas dépasser 10 heures.");
        }
        return creneau;
    }

    private void verifierDroitAnnulation(Reservation reservation) {
        if (reservation.getUtilisateurId().equals(utilisateurCourant.id())) {
            return;
        }
        Role role = utilisateurCourant.role();
        if (role == Role.GESTIONNAIRE || role == Role.ADMIN) {
            utilisateurCourant.verifierAccesSite(reservation.getSiteId());
            return;
        }
        throw new AccessDeniedException("Réservation d'un autre membre");
    }

    private static ConflitReservationException conflit(Espace espace, Creneau creneau) {
        return new ConflitReservationException(
                "Le poste " + espace.getCode() + " n'est pas disponible sur ce créneau. Voici d'autres postes libres.",
                espace.getSiteId(), espace.getId(), creneau);
    }

    private static boolean estChevauchement(DataIntegrityViolationException e) {
        return e.getMostSpecificCause() instanceof SQLException sql
                && SQLSTATE_EXCLUSION.equals(sql.getSQLState());
    }

    private static ReservationModifiee evenement(ReservationModifiee.Type type, Reservation r) {
        return new ReservationModifiee(type, r.getSiteId(), r.getEspace().getId(), r.getEspace().getCode(),
                r.getEspace().getZone().getCode(), r.getDebut(), r.getFin());
    }
}
