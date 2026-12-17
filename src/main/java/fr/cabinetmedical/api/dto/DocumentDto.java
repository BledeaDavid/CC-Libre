package fr.cabinetmedical.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

/**
 * Métadonnées d'un document joint à une consultation.
 *
 * @param id          identifiant du document
 * @param nomFichier  nom du fichier
 * @param typeContenu type MIME
 * @param taille      taille en octets
 * @param dateAjout   date et heure d'ajout
 */
@Schema(description = "Document joint à une consultation")
public record DocumentDto(
        @Schema(description = "Identifiant du document", example = "3")
        Long id,
        @Schema(description = "Nom du fichier", example = "compte-rendu.pdf")
        String nomFichier,
        @Schema(description = "Type MIME", example = "application/pdf")
        String typeContenu,
        @Schema(description = "Taille en octets", example = "48213")
        long taille,
        @Schema(description = "Date et heure d'ajout", example = "2026-12-14T10:42:00")
        LocalDateTime dateAjout) {
}
