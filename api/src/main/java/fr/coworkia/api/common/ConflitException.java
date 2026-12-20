package fr.coworkia.api.common;

/** Action impossible dans l'état actuel de la ressource (réponse 409). */
public class ConflitException extends RuntimeException {

    public ConflitException(String message) {
        super(message);
    }
}
