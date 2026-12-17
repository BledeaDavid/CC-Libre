package fr.cabinetmedical.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Médicament exposé par l'API.
 *
 * @param code    code du médicament
 * @param libelle libellé du médicament
 */
@Schema(description = "Médicament")
public record MedicamentDto(
        @Schema(description = "Code du médicament", example = "PARA1000")
        String code,
        @Schema(description = "Libellé", example = "Paracétamol 1000 mg, comprimé")
        String libelle) {
}
