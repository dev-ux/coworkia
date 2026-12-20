package fr.coworkia.api.zones.dto;

import jakarta.validation.constraints.NotNull;

public record ModificationEspaceRequete(
        @NotNull(message = "Indiquez si le poste doit être actif (true) ou désactivé (false).")
        Boolean actif) {
}
