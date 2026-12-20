package fr.coworkia.api.zones.service;

import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import fr.coworkia.api.common.Creneau;
import fr.coworkia.api.common.RessourceIntrouvableException;
import fr.coworkia.api.common.securite.UtilisateurCourant;
import fr.coworkia.api.zones.domain.Espace;
import fr.coworkia.api.zones.dto.EspaceDto;
import fr.coworkia.api.zones.evenement.PosteModifie;
import fr.coworkia.api.zones.repository.EspaceRepository;

/**
 * Gestion des postes par l'administrateur.
 * Un poste désactivé reste affiché (avec son état) mais ne peut plus être réservé.
 * Les réservations déjà faites sur ce poste ne sont pas annulées automatiquement :
 * c'est au gestionnaire de prévenir les membres concernés.
 */
@Service
public class AdminEspaceService {

    private static final Logger AUDIT = LoggerFactory.getLogger("audit");

    private final EspaceRepository espaces;
    private final ZoneService zoneService;
    private final UtilisateurCourant utilisateurCourant;
    private final ApplicationEventPublisher evenements;

    public AdminEspaceService(EspaceRepository espaces, ZoneService zoneService,
                              UtilisateurCourant utilisateurCourant, ApplicationEventPublisher evenements) {
        this.espaces = espaces;
        this.zoneService = zoneService;
        this.utilisateurCourant = utilisateurCourant;
        this.evenements = evenements;
    }

    /** Double contrôle : la route /api/admin/** est déjà réservée à l'ADMIN dans SecurityConfig. */
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public EspaceDto changerActivation(UUID espaceId, boolean actif) {
        Espace espace = espaces.findById(espaceId)
                .orElseThrow(() -> new RessourceIntrouvableException("Poste introuvable."));
        utilisateurCourant.verifierAccesSite(espace.getSiteId());

        if (actif) {
            espace.activer();
        } else {
            espace.desactiver();
        }
        espaces.flush();
        AUDIT.info("poste_{} poste={} par={}", actif ? "active" : "desactive",
                espace.getCode(), utilisateurCourant.id());
        evenements.publishEvent(new PosteModifie(espace.getSiteId(), espace.getId(), espace.getCode(),
                espace.getZone().getCode(), actif));

        // État actuel du poste, calculé comme pour le plan
        return zoneService.etatsDesPostes(espace.getSiteId(), Creneau.pourConsultation(null, null)).stream()
                .filter(e -> e.id().equals(espaceId))
                .findFirst()
                .orElseThrow();
    }
}
