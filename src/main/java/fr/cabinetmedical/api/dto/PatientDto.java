package fr.cabinetmedical.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Patient exposé par l'API.
 *
 * @param numeroSecuriteSociale numéro de sécurité sociale
 * @param nom                   nom du patient
 */
@Schema(description = "Patient")
public record PatientDto(
        @Schema(description = "Numéro de sécurité sociale", example = "185057512345623")
        String numeroSecuriteSociale,
        @Schema(description = "Nom du patient", example = "Jean Dupont")
        String nom) {
}
