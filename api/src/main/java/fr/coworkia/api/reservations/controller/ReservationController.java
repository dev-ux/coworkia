package fr.coworkia.api.reservations.controller;

import java.net.URI;
import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import fr.coworkia.api.reservations.dto.ReservationDto;
import fr.coworkia.api.reservations.dto.ReservationRequete;
import fr.coworkia.api.reservations.service.ConflitReservationException;
import fr.coworkia.api.reservations.service.ReservationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/reservations")
@Tag(name = "Réservations")
public class ReservationController {

    private final ReservationService reservationService;

    public ReservationController(ReservationService reservationService) {
        this.reservationService = reservationService;
    }

    @PostMapping
    @Operation(summary = "Réserver un poste sur un créneau (MEMBRE)",
               description = "409 si le poste n'est pas disponible : la réponse propose alors d'autres postes libres.")
    public ResponseEntity<ReservationDto> reserver(@Valid @RequestBody ReservationRequete requete) {
        ReservationDto reservation = reservationService.reserver(requete);
        return ResponseEntity.created(URI.create("/api/reservations/" + reservation.id())).body(reservation);
    }

    @GetMapping("/moi")
    @Operation(summary = "Mes réservations (MEMBRE)")
    public List<ReservationDto> mesReservations(
            @Parameter(description = "false : à venir et en cours ; true : passées et annulées (50 dernières)")
            @RequestParam(defaultValue = "false") boolean historique) {
        return reservationService.mesReservations(historique);
    }

    @DeleteMapping("/{reservationId}")
    @Operation(summary = "Annuler une réservation",
               description = "Par le membre qui l'a faite, ou par un gestionnaire / administrateur du site.")
    public ReservationDto annuler(@PathVariable UUID reservationId) {
        return reservationService.annuler(reservationId);
    }

    /** 409 avec, en plus du message, une liste de postes libres sur le même créneau. */
    @ExceptionHandler(ConflitReservationException.class)
    public ResponseEntity<ProblemDetail> conflit(ConflitReservationException e) {
        ProblemDetail probleme = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, e.getMessage());
        probleme.setTitle("Poste indisponible");
        probleme.setProperty("alternatives", reservationService.alternatives(e));
        return ResponseEntity.status(HttpStatus.CONFLICT).body(probleme);
    }
}
