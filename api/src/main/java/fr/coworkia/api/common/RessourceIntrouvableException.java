package fr.coworkia.api.common;

/** Ressource demandée inexistante : réponse 404. */
public class RessourceIntrouvableException extends RuntimeException {

    public RessourceIntrouvableException(String message) {
        super(message);
    }
}
