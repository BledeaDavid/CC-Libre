package fr.cabinetmedical.api.controller;

import fr.cabinetmedical.api.dto.ConsultationDto;
import fr.cabinetmedical.api.dto.ConsultationRequest;
import fr.cabinetmedical.api.service.ConsultationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

/**
 * Planning des consultations : détail, programmation, modification et suppression des
 * consultations programmées (à venir).
 * <p>Accessible à tout utilisateur authentifié (secrétariat compris).</p>
 */
@RestController
@RequestMapping("/api/consultations")
@Tag(name = "Consultations", description = "Planning : programmer, modifier ou supprimer une consultation à venir")
public class ConsultationController {

    private final ConsultationService consultationService;

    /**
     * Crée le contrôleur.
     *
     * @param consultationService service des consultations
     */
    public ConsultationController(ConsultationService consultationService) {
        this.consultationService = consultationService;
    }

    /**
     * Détail d'une consultation.
     *
     * @param numero numéro de la consultation
     * @return la consultation
     */
    @GetMapping("/{numero}")
    @Operation(summary = "Détail d'une consultation")
    @ApiResponse(responseCode = "200", description = "Consultation trouvée")
    @ApiResponse(responseCode = "404", description = "Consultation introuvable",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetail.class)))
    public ConsultationDto trouver(@Parameter(description = "Numéro de la consultation") @PathVariable Long numero) {
        return consultationService.trouver(numero);
    }

    /**
     * Programme une consultation.
     *
     * @param requete date (future), patient et médecin
     * @return la consultation créée, avec l'en-tête {@code Location}
     */
    @PostMapping
    @Operation(summary = "Programmer une consultation",
            description = "Crée une consultation à une date future pour un patient et un médecin existants. "
                    + "Le médecin ne doit pas déjà avoir une consultation au même créneau.")
    @ApiResponse(responseCode = "201", description = "Consultation programmée")
    @ApiResponse(responseCode = "400", description = "Données invalides",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Patient ou médecin introuvable",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Le médecin a déjà une consultation à ce créneau",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "422", description = "La date n'est pas dans le futur",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<ConsultationDto> programmer(@Valid @RequestBody ConsultationRequest requete) {
        ConsultationDto consultation = consultationService.programmer(requete);
        URI emplacement = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{numero}")
                .buildAndExpand(consultation.numero())
                .toUri();
        return ResponseEntity.created(emplacement).body(consultation);
    }

    /**
     * Modifie une consultation programmée.
     *
     * @param numero  numéro de la consultation
     * @param requete nouvelles date (future), patient et médecin
     * @return la consultation modifiée
     */
    @PutMapping("/{numero}")
    @Operation(summary = "Modifier une consultation programmée",
            description = "Remplace la date, le patient et le médecin d'une consultation à venir. "
                    + "Une consultation passée ne peut plus être modifiée.")
    @ApiResponse(responseCode = "200", description = "Consultation modifiée")
    @ApiResponse(responseCode = "400", description = "Données invalides",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Consultation, patient ou médecin introuvable",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Consultation déjà passée ou créneau du médecin occupé",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "422", description = "La nouvelle date n'est pas dans le futur",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetail.class)))
    public ConsultationDto modifier(@Parameter(description = "Numéro de la consultation") @PathVariable Long numero,
                                    @Valid @RequestBody ConsultationRequest requete) {
        return consultationService.modifier(numero, requete);
    }

    /**
     * Supprime une consultation programmée, avec ses prescriptions et ses documents joints.
     *
     * @param numero numéro de la consultation
     */
    @DeleteMapping("/{numero}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Supprimer une consultation programmée",
            description = "Annule une consultation à venir. Une consultation passée ne peut pas être supprimée.")
    @ApiResponse(responseCode = "204", description = "Consultation supprimée")
    @ApiResponse(responseCode = "404", description = "Consultation introuvable",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Consultation déjà passée",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetail.class)))
    public void supprimer(@Parameter(description = "Numéro de la consultation") @PathVariable Long numero) {
        consultationService.supprimer(numero);
    }
}
