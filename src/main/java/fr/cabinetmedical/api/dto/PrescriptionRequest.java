package fr.cabinetmedical.api.dto;

import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import java.util.List;

/**
 * Prescription complète d'une consultation. À la création, elle contient au moins un médicament ;
 * à la modification, elle remplace intégralement la précédente et une liste vide supprime la prescription.
 *
 * @param medicaments lignes de prescription
 */
@Schema(description = "Prescription complète d'une consultation")
public record PrescriptionRequest(
        @ArraySchema(arraySchema = @Schema(description = "Médicaments prescrits (au moins un à la création ; "
                + "en modification, une liste vide supprime la prescription)"))
        @NotNull(message = "La liste des médicaments est obligatoire")
        List<@NotNull(message = "Une ligne de prescription ne peut pas être nulle") @Valid LignePrescriptionRequest>
                medicaments) {
}
