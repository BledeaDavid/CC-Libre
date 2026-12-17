package fr.cabinetmedical.api.controller;

import fr.cabinetmedical.api.dto.MedicamentDto;
import fr.cabinetmedical.api.dto.PageResponse;
import fr.cabinetmedical.api.service.MedicamentService;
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
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Référentiel des médicaments, utile pour composer une prescription.
 * <p>Accessible à tout utilisateur authentifié.</p>
 */
@RestController
@RequestMapping("/api/medicaments")
@Tag(name = "Médicaments", description = "Référentiel des médicaments")
public class MedicamentController {

    private final MedicamentService medicamentService;

    /**
     * Crée le contrôleur.
     *
     * @param medicamentService service des médicaments
     */
    public MedicamentController(MedicamentService medicamentService) {
        this.medicamentService = medicamentService;
    }

    /**
     * Liste paginée des médicaments, avec recherche optionnelle.
     *
     * @param recherche terme recherché dans le libellé ou le code
     * @param pageable  pagination ({@code page}, {@code size}) et tri ({@code sort}), par défaut sur le libellé
     * @return la page de médicaments
     */
    @GetMapping
    @Operation(summary = "Lister les médicaments",
            description = "Liste paginée des médicaments. Recherche optionnelle (insensible à la casse) sur le "
                    + "libellé ou le code.")
    @ApiResponse(responseCode = "200", description = "Page de médicaments")
    @ApiResponse(responseCode = "400", description = "Paramètre de recherche, de pagination ou de tri invalide",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetail.class)))
    public PageResponse<MedicamentDto> lister(
            @Parameter(description = "Terme recherché dans le libellé ou le code", example = "parac")
            @RequestParam(required = false)
            @Size(max = 100, message = "Le terme de recherche comporte au plus 100 caractères") String recherche,
            @ParameterObject @PageableDefault(size = 20, sort = "libelle") Pageable pageable) {
        return medicamentService.rechercher(recherche, pageable);
    }
}
