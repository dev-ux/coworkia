package fr.coworkia.api.common;

import java.util.LinkedHashMap;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.ErrorResponse;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import fr.coworkia.api.auth.service.AuthentificationException;
import fr.coworkia.api.auth.service.TropDeTentativesException;

/**
 * Transforme les exceptions en réponses JSON homogènes (RFC 9457 "problem details").
 * Les messages sont rédigés pour être affichés tels quels à l'utilisateur :
 * ils disent ce qui ne va pas et comment le corriger.
 */
@RestControllerAdvice
public class GestionnaireErreurs {

    private static final Logger LOG = LoggerFactory.getLogger(GestionnaireErreurs.class);

    /** 400 : données invalides, avec le détail par champ (pour aria-describedby côté front). */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail donneesInvalides(MethodArgumentNotValidException e) {
        ProblemDetail probleme = ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST, "Certains champs ne sont pas valides.");
        probleme.setTitle("Données invalides");
        Map<String, String> erreurs = new LinkedHashMap<>();
        for (FieldError erreur : e.getBindingResult().getFieldErrors()) {
            erreurs.putIfAbsent(erreur.getField(), erreur.getDefaultMessage());
        }
        probleme.setProperty("erreurs", erreurs);
        return probleme;
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ProblemDetail corpsIllisible(HttpMessageNotReadableException e) {
        ProblemDetail probleme = ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST, "Le corps de la requête est absent ou mal formé.");
        probleme.setTitle("Requête invalide");
        return probleme;
    }

    @ExceptionHandler(RequeteInvalideException.class)
    public ProblemDetail requeteInvalide(RequeteInvalideException e) {
        ProblemDetail probleme = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage());
        probleme.setTitle("Requête invalide");
        return probleme;
    }

    /** Paramètre d'URL au mauvais format (date, identifiant...). */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ProblemDetail parametreInvalide(MethodArgumentTypeMismatchException e) {
        String detail = "Le paramètre « " + e.getName() + " » n'est pas au bon format.";
        Class<?> type = e.getRequiredType();
        if (type != null && java.time.temporal.Temporal.class.isAssignableFrom(type)) {
            detail += type == java.time.LocalDate.class
                    ? " Format attendu : 2027-01-07."
                    : " Format attendu : 2027-01-07T09:00:00+01:00.";
        } else if (type != null && type.isEnum()) {
            detail += " Valeurs possibles : " + java.util.Arrays.toString(type.getEnumConstants()) + ".";
        }
        ProblemDetail probleme = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, detail);
        probleme.setTitle("Requête invalide");
        return probleme;
    }

    @ExceptionHandler(RessourceIntrouvableException.class)
    public ProblemDetail introuvable(RessourceIntrouvableException e) {
        ProblemDetail probleme = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
        probleme.setTitle("Introuvable");
        return probleme;
    }

    @ExceptionHandler(ConflitException.class)
    public ProblemDetail conflit(ConflitException e) {
        ProblemDetail probleme = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, e.getMessage());
        probleme.setTitle("Action impossible");
        return probleme;
    }

    /** Deux modifications simultanées de la même ressource (@Version) : la seconde est refusée. */
    @ExceptionHandler(OptimisticLockingFailureException.class)
    public ProblemDetail modificationConcurrente(OptimisticLockingFailureException e) {
        ProblemDetail probleme = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT,
                "Cette ressource vient d'être modifiée par quelqu'un d'autre. Rechargez la page et réessayez.");
        probleme.setTitle("Modification concurrente");
        return probleme;
    }

    @ExceptionHandler(AuthentificationException.class)
    public ProblemDetail authentification(AuthentificationException e) {
        ProblemDetail probleme = ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, e.getMessage());
        probleme.setTitle("Authentification refusée");
        return probleme;
    }

    /** 429 : limite de tentatives atteinte. Retry-After indique au client combien de secondes attendre. */
    @ExceptionHandler(TropDeTentativesException.class)
    public ResponseEntity<ProblemDetail> tropDeTentatives(TropDeTentativesException e) {
        ProblemDetail probleme = ProblemDetail.forStatusAndDetail(HttpStatus.TOO_MANY_REQUESTS, e.getMessage());
        probleme.setTitle("Trop de tentatives");
        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                .header(HttpHeaders.RETRY_AFTER, String.valueOf(Math.max(1, e.getAttente().toSeconds())))
                .body(probleme);
    }

    /** 403 levé par @PreAuthorize ou par un contrôle de propriété dans un service. */
    @ExceptionHandler(AccessDeniedException.class)
    public ProblemDetail accesRefuse(AccessDeniedException e) {
        ProblemDetail probleme = ProblemDetail.forStatusAndDetail(
                HttpStatus.FORBIDDEN, "Vous n'avez pas les droits pour cette action.");
        probleme.setTitle("Accès refusé");
        return probleme;
    }

    /**
     * 500 : on journalise le détail mais on ne le renvoie jamais au client.
     * Les exceptions de Spring MVC (404, 405, 415...) gardent leur propre statut.
     */
    @ExceptionHandler(Exception.class)
    public ProblemDetail erreurInattendue(Exception e) {
        if (e instanceof ErrorResponse erreurSpring) {
            return erreurSpring.getBody();
        }
        LOG.error("Erreur inattendue", e);
        ProblemDetail probleme = ProblemDetail.forStatusAndDetail(
                HttpStatus.INTERNAL_SERVER_ERROR, "Une erreur inattendue est survenue. Réessayez plus tard.");
        probleme.setTitle("Erreur interne");
        return probleme;
    }
}
