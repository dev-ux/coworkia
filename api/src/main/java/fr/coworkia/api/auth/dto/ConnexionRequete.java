package fr.coworkia.api.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ConnexionRequete(
        @NotBlank(message = "L'adresse e-mail est obligatoire.")
        @Email(message = "L'adresse e-mail n'est pas valide (exemple : prenom.nom@domaine.fr).")
        @Size(max = 255)
        String email,

        @NotBlank(message = "Le mot de passe est obligatoire.")
        @Size(max = 128)
        String motDePasse) {

    /** Ne jamais afficher le mot de passe, même dans les logs de debug. */
    @Override
    public String toString() {
        return "ConnexionRequete[email=" + email + "]";
    }
}
