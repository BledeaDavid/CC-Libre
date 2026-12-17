package fr.cabinetmedical.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/**
 * Utilisateur authentifié par le jeton courant.
 *
 * @param login login de l'utilisateur
 * @param roles rôles portés par le jeton
 */
@Schema(description = "Utilisateur connecté")
public record UtilisateurConnecteDto(
        @Schema(description = "Login", example = "medecin")
        String login,
        @Schema(description = "Rôles", example = "[\"MEDECIN\"]")
        List<String> roles) {

    /** Copie défensive de la liste des rôles. */
    public UtilisateurConnecteDto {
        roles = roles == null ? List.of() : List.copyOf(roles);
    }
}
