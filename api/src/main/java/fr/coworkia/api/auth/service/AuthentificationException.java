package fr.coworkia.api.auth.service;

/**
 * Échec d'authentification (identifiants ou jeton invalides).
 * Le message est toujours générique : on ne dit pas si c'est l'e-mail
 * ou le mot de passe qui est faux.
 */
public class AuthentificationException extends RuntimeException {

    public AuthentificationException(String message) {
        super(message);
    }
}
