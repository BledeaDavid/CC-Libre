package fr.cabinetmedical.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Médicament prescrit lors d'une consultation.
 *
 * @param codeMedicament    code du médicament
 * @param libelleMedicament libellé du médicament
 * @param nombrePrises      nombre de prises
 */
@Schema(description = "Médicament prescrit")
public record PrescriptionDto(
        @Schema(description = "Code du médicament", example = "PARA1000")
        String codeMedicament,
        @Schema(description = "Libellé du médicament", example = "Paracétamol 1000 mg, comprimé")
        String libelleMedicament,
        @Schema(description = "Nombre de prises", example = "3")
        int nombrePrises) {
}
