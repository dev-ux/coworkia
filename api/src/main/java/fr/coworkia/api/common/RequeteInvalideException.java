package fr.coworkia.api.common;

/** Requête incohérente détectée par une règle métier : réponse 400 avec un message explicite. */
public class RequeteInvalideException extends RuntimeException {

    public RequeteInvalideException(String message) {
        super(message);
    }
}
