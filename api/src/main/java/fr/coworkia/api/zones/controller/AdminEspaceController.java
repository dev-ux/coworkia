package fr.coworkia.api.zones.controller;

import java.util.UUID;

import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import fr.coworkia.api.zones.dto.EspaceDto;
import fr.coworkia.api.zones.dto.ModificationEspaceRequete;
import fr.coworkia.api.zones.service.AdminEspaceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/admin/espaces")
@Tag(name = "Administration")
public class AdminEspaceController {

    private final AdminEspaceService adminEspaceService;

    public AdminEspaceController(AdminEspaceService adminEspaceService) {
        this.adminEspaceService = adminEspaceService;
    }

    @PatchMapping("/{espaceId}")
    @Operation(summary = "Activer ou désactiver un poste (ADMIN)",
               description = "Un poste désactivé reste visible sur le plan mais n'est plus réservable.")
    public EspaceDto modifier(@PathVariable UUID espaceId, @Valid @RequestBody ModificationEspaceRequete requete) {
        return adminEspaceService.changerActivation(espaceId, requete.actif());
    }
}
