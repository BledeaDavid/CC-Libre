package fr.cabinetmedical.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Jeton d'accès délivré après une authentification réussie.
 *
 * @param accessToken jeton JWT signé
 * @param tokenType   type de jeton, toujours {@code Bearer}
 * @param expiresIn   durée de validité en secondes
 */
@Schema(description = "Jeton d'accès JWT")
public record TokenResponse(
        @Schema(description = "Jeton JWT à transmettre dans l'en-tête Authorization",
                example = "eyJhbGciOiJIUzI1NiJ9...")
        String accessToken,
        @Schema(description = "Type de jeton", example = "Bearer")
        String tokenType,
        @Schema(description = "Durée de validité en secondes", example = "3600")
        long expiresIn) {
}
