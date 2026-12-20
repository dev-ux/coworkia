package fr.coworkia.api.reservations.dto;

import java.time.Instant;
import java.util.UUID;

import fr.coworkia.api.reservations.domain.Reservation;
import fr.coworkia.api.reservations.domain.StatutReservation;

/** Une réservation, avec de quoi l'afficher sans autre appel (poste, salle). Dates en UTC (ISO 8601). */
public record ReservationDto(
        UUID id,
        UUID espaceId,
        String espaceCode,
        String zoneCode,
        String zoneNom,
        Instant debut,
        Instant fin,
        StatutReservation statut,
        Instant creeLe,
        Instant annuleeLe) {

    public static ReservationDto de(Reservation r, Instant maintenant) {
        return new ReservationDto(
                r.getId(),
                r.getEspace().getId(),
                r.getEspace().getCode(),
                r.getEspace().getZone().getCode(),
                r.getEspace().getZone().getNom(),
                r.getDebut(),
                r.getFin(),
                r.statutAffiche(maintenant),
                r.getCreeLe(),
                r.getAnnuleeLe());
    }
}
