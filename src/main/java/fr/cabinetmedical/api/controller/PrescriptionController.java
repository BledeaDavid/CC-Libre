package fr.cabinetmedical.api.controller;

import fr.cabinetmedical.api.dto.PrescriptionDto;
import fr.cabinetmedical.api.dto.PrescriptionRequest;
import fr.cabinetmedical.api.service.PrescriptionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

/**
 * Médicaments prescrits lors d'une consultation.
 * <p>Données médicales : réservé au rôle {@code MEDECIN} (et donc {@code ADMIN} par hiérarchie).</p>
 */
@RestController
@RequestMapping("/api/consultations/{numero}/prescriptions")
@PreAuthorize("hasRole('MEDECIN')")
@Tag(name = "Prescriptions", description = "Médicaments prescrits lors d'une consultation (personnel médical)")
public class PrescriptionController {

    private final PrescriptionService prescriptionService;

    /**
     * Crée le contrôleur.
     *
     * @param prescriptionService service des prescriptions
     */
    public PrescriptionController(PrescriptionService prescriptionService) {
        this.prescriptionService = prescriptionService;
    }

    /**
     * Détaille les médicaments prescrits dans une consultation.
     *
     * @param numero numéro de la consultation
     * @return les médicaments prescrits et leur nombre de prises
     */
    @GetMapping
    @Operation(summary = "Détailler les médicaments prescrits dans une consultation")
    @ApiResponse(responseCode = "200", description = "Médicaments prescrits (liste éventuellement vide)")
    @ApiResponse(responseCode = "403", description = "Réservé au personnel médical",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Consultation introuvable",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetail.class)))
    public List<PrescriptionDto> lister(@Parameter(description = "Numéro de la consultation") @PathVariable Long numero) {
        return prescriptionService.lister(numero);
    }

    /**
     * Crée la prescription d'une consultation qui n'en a pas encore.
     *
     * @param numero  numéro de la consultation
     * @param requete médicaments prescrits (au moins un)
     * @return la prescription créée, avec l'en-tête {@code Location}
     */
    @PostMapping
    @Operation(summary = "Créer la prescription d'une consultation",
            description = "Prescrit les médicaments (au moins un) d'une consultation qui n'a pas encore de "
                    + "prescription. Pour changer une prescription existante, utiliser PUT.")
    @ApiResponse(responseCode = "201", description = "Prescription créée")
    @ApiResponse(responseCode = "400", description = "Données invalides",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "403", description = "Réservé au personnel médical",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Consultation ou médicament introuvable",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "La consultation a déjà une prescription",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "422", description = "Liste vide ou médicament présent plusieurs fois",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<List<PrescriptionDto>> creer(
            @Parameter(description = "Numéro de la consultation") @PathVariable Long numero,
            @Valid @RequestBody PrescriptionRequest requete) {
        List<PrescriptionDto> prescription = prescriptionService.creer(numero, requete);
        URI emplacement = ServletUriComponentsBuilder.fromCurrentRequestUri().build().toUri();
        return ResponseEntity.created(emplacement).body(prescription);
    }

    /**
     * Modifie la prescription existante d'une consultation.
     *
     * @param numero  numéro de la consultation
     * @param requete nouvelle liste de médicaments (liste vide : la prescription est supprimée)
     * @return la prescription résultante
     */
    @PutMapping
    @Operation(summary = "Modifier la prescription d'une consultation",
            description = "Remplace la liste des médicaments d'une prescription existante : les médicaments absents "
                    + "de la liste sont retirés, les autres sont ajoutés ou mis à jour. Une liste vide supprime la "
                    + "prescription. Pour une consultation sans prescription, utiliser POST.")
    @ApiResponse(responseCode = "200", description = "Prescription modifiée")
    @ApiResponse(responseCode = "400", description = "Données invalides",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "403", description = "Réservé au personnel médical",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Consultation, prescription ou médicament introuvable",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "422", description = "Médicament présent plusieurs fois",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetail.class)))
    public List<PrescriptionDto> modifier(@Parameter(description = "Numéro de la consultation") @PathVariable Long numero,
                                          @Valid @RequestBody PrescriptionRequest requete) {
        return prescriptionService.modifier(numero, requete);
    }
}
