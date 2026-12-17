package fr.cabinetmedical.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Médecin exposé par l'API.
 *
 * @param matricule matricule du médecin
 * @param nom       nom du médecin
 */
@Schema(description = "Médecin")
public record MedecinDto(
        @Schema(description = "Matricule", example = "MED001")
        String matricule,
        @Schema(description = "Nom du médecin", example = "Sophie Martin")
        String nom) {
}
