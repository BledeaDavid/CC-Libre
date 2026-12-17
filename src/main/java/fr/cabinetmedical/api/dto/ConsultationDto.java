package fr.cabinetmedical.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

/**
 * Consultation exposée par l'API.
 *
 * @param numero           numéro de la consultation
 * @param dateConsultation date et heure de la consultation
 * @param patient          patient assistant à la consultation
 * @param medecin          médecin donnant la consultation
 */
@Schema(description = "Consultation")
public record ConsultationDto(
        @Schema(description = "Numéro de la consultation", example = "12")
        Long numero,
        @Schema(description = "Date et heure de la consultation", example = "2027-01-15T10:30:00")
        LocalDateTime dateConsultation,
        @Schema(description = "Patient")
        PatientDto patient,
        @Schema(description = "Médecin")
        MedecinDto medecin) {
}
