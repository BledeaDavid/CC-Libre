package fr.cabinetmedical.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

/**
 * Données de programmation ou de modification d'une consultation.
 * <p>Le caractère futur de la date est une règle métier vérifiée par le domaine
 * ({@link fr.cabinetmedical.api.entity.Consultation}).</p>
 *
 * @param dateConsultation      date et heure de la consultation (future)
 * @param numeroSecuriteSociale numéro de sécurité sociale du patient
 * @param matriculeMedecin      matricule du médecin
 */
@Schema(description = "Programmation d'une consultation")
public record ConsultationRequest(
        @Schema(description = "Date et heure de la consultation, dans le futur", example = "2027-01-15T10:30:00")
        @NotNull(message = "La date de consultation est obligatoire")
        LocalDateTime dateConsultation,

        @Schema(description = "Numéro de sécurité sociale du patient", example = "185057512345623")
        @NotBlank(message = "Le numéro de sécurité sociale du patient est obligatoire")
        @Size(max = 15, message = "Le numéro de sécurité sociale comporte au plus 15 caractères")
        String numeroSecuriteSociale,

        @Schema(description = "Matricule du médecin", example = "MED001")
        @NotBlank(message = "Le matricule du médecin est obligatoire")
        @Size(max = 20, message = "Le matricule comporte au plus 20 caractères")
        String matriculeMedecin) {
}
