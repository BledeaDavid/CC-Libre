package fr.cabinetmedical.api.controller;

import fr.cabinetmedical.api.dto.MedecinDto;
import fr.cabinetmedical.api.dto.PageResponse;
import fr.cabinetmedical.api.service.MedecinService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Size;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Annuaire des médecins.
 * <p>Accessible à tout utilisateur authentifié.</p>
 */
@RestController
@RequestMapping("/api/medecins")
@Tag(name = "Médecins", description = "Annuaire des médecins")
public class MedecinController {

    private final MedecinService medecinService;

    /**
     * Crée le contrôleur.
     *
     * @param medecinService service des médecins
     */
    public MedecinController(MedecinService medecinService) {
        this.medecinService = medecinService;
    }

    /**
     * Liste paginée des médecins, avec recherche optionnelle.
     *
     * @param recherche terme recherché dans le nom ou le matricule
     * @param pageable  pagination ({@code page}, {@code size}) et tri ({@code sort}), par défaut sur le nom
     * @return la page de médecins
     */
    @GetMapping
    @Operation(summary = "Lister les médecins",
            description = "Liste paginée des médecins. Recherche optionnelle (insensible à la casse) sur le nom "
                    + "ou le matricule.")
    @ApiResponse(responseCode = "200", description = "Page de médecins")
    @ApiResponse(responseCode = "400", description = "Paramètre de recherche, de pagination ou de tri invalide",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetail.class)))
    public PageResponse<MedecinDto> lister(
            @Parameter(description = "Terme recherché dans le nom ou le matricule", example = "martin")
            @RequestParam(required = false)
            @Size(max = 100, message = "Le terme de recherche comporte au plus 100 caractères") String recherche,
            @ParameterObject @PageableDefault(size = 20, sort = "nom") Pageable pageable) {
        return medecinService.rechercher(recherche, pageable);
    }

    /**
     * Détail d'un médecin.
     *
     * @param matricule matricule du médecin
     * @return le médecin
     */
    @GetMapping("/{matricule}")
    @Operation(summary = "Détail d'un médecin")
    @ApiResponse(responseCode = "200", description = "Médecin trouvé")
    @ApiResponse(responseCode = "404", description = "Médecin introuvable",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetail.class)))
    public MedecinDto trouver(@Parameter(description = "Matricule", example = "MED001") @PathVariable String matricule) {
        return medecinService.trouver(matricule);
    }
}
