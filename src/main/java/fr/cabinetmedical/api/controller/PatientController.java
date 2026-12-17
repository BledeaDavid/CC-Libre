package fr.cabinetmedical.api.controller;

import fr.cabinetmedical.api.dto.ConsultationDto;
import fr.cabinetmedical.api.dto.PageResponse;
import fr.cabinetmedical.api.dto.PatientDto;
import fr.cabinetmedical.api.service.ConsultationService;
import fr.cabinetmedical.api.service.PatientService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Size;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Annuaire des patients et historique de leurs consultations.
 * <p>Accessible à tout utilisateur authentifié.</p>
 */
@RestController
@RequestMapping("/api/patients")
@Tag(name = "Patients", description = "Annuaire des patients et consultations de chaque patient")
public class PatientController {

    private final PatientService patientService;
    private final ConsultationService consultationService;

    /**
     * Crée le contrôleur.
     *
     * @param patientService      service des patients
     * @param consultationService service des consultations
     */
    public PatientController(PatientService patientService, ConsultationService consultationService) {
        this.patientService = patientService;
        this.consultationService = consultationService;
    }

    /**
     * Liste paginée des patients, avec recherche optionnelle.
     *
     * @param recherche terme recherché dans le nom ou le numéro de sécurité sociale
     * @param pageable  pagination ({@code page}, {@code size}) et tri ({@code sort}), par défaut sur le nom
     * @return la page de patients
     */
    @GetMapping
    @Operation(summary = "Lister les patients",
            description = "Liste paginée des patients. Recherche optionnelle (insensible à la casse) sur le nom "
                    + "ou le numéro de sécurité sociale.")
    @ApiResponse(responseCode = "200", description = "Page de patients")
    @ApiResponse(responseCode = "400", description = "Paramètre de recherche, de pagination ou de tri invalide",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetail.class)))
    public PageResponse<PatientDto> lister(
            @Parameter(description = "Terme recherché dans le nom ou le n° de sécurité sociale", example = "dupont")
            @RequestParam(required = false)
            @Size(max = 100, message = "Le terme de recherche comporte au plus 100 caractères") String recherche,
            @ParameterObject @PageableDefault(size = 20, sort = "nom") Pageable pageable) {
        return patientService.rechercher(recherche, pageable);
    }

    /**
     * Détail d'un patient.
     *
     * @param numeroSecuriteSociale numéro de sécurité sociale
     * @return le patient
     */
    @GetMapping("/{numeroSecuriteSociale}")
    @Operation(summary = "Détail d'un patient")
    @ApiResponse(responseCode = "200", description = "Patient trouvé")
    @ApiResponse(responseCode = "404", description = "Patient introuvable",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetail.class)))
    public PatientDto trouver(
            @Parameter(description = "Numéro de sécurité sociale", example = "185057512345623")
            @PathVariable String numeroSecuriteSociale) {
        return patientService.trouver(numeroSecuriteSociale);
    }

    /**
     * Liste paginée des consultations d'un patient.
     *
     * @param numeroSecuriteSociale numéro de sécurité sociale du patient
     * @param pageable              pagination et tri, par défaut de la plus récente à la plus ancienne
     * @return la page de consultations
     */
    @GetMapping("/{numeroSecuriteSociale}/consultations")
    @Operation(summary = "Lister les consultations d'un patient",
            description = "Liste paginée des consultations (passées et programmées) d'un patient, "
                    + "de la plus récente à la plus ancienne par défaut.")
    @ApiResponse(responseCode = "200", description = "Page de consultations")
    @ApiResponse(responseCode = "404", description = "Patient introuvable",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetail.class)))
    public PageResponse<ConsultationDto> consultations(
            @Parameter(description = "Numéro de sécurité sociale", example = "185057512345623")
            @PathVariable String numeroSecuriteSociale,
            @ParameterObject @PageableDefault(size = 20, sort = "dateConsultation", direction = Sort.Direction.DESC)
            Pageable pageable) {
        return consultationService.listerParPatient(numeroSecuriteSociale, pageable);
    }
}
