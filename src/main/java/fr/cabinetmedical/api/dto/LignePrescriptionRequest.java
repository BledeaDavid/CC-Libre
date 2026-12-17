package fr.cabinetmedical.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/**
 * Ligne d'une prescription : médicament et nombre de prises.
 *
 * @param codeMedicament code du médicament
 * @param nombrePrises   nombre de prises (strictement positif)
 */
@Schema(description = "Ligne de prescription")
public record LignePrescriptionRequest(
        @Schema(description = "Code du médicament", example = "PARA1000")
        @NotBlank(message = "Le code du médicament est obligatoire")
        String codeMedicament,

        @Schema(description = "Nombre de prises", example = "3")
        @NotNull(message = "Le nombre de prises est obligatoire")
        @Positive(message = "Le nombre de prises doit être strictement positif")
        Integer nombrePrises) {
}
