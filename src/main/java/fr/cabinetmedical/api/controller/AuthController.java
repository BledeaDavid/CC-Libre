package fr.cabinetmedical.api.controller;

import fr.cabinetmedical.api.dto.LoginRequest;
import fr.cabinetmedical.api.dto.TokenResponse;
import fr.cabinetmedical.api.dto.UtilisateurConnecteDto;
import fr.cabinetmedical.api.security.JwtService;
import fr.cabinetmedical.api.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Authentification : obtention d'un jeton JWT et identité de l'utilisateur connecté.
 */
@RestController
@RequestMapping("/api/auth")
@Tag(name = "Authentification", description = "Connexion par login / mot de passe et obtention d'un jeton JWT")
public class AuthController {

    private final AuthService authService;

    /**
     * Crée le contrôleur.
     *
     * @param authService service d'authentification
     */
    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    /**
     * Connexion à l'API.
     *
     * @param requete login et mot de passe
     * @return le jeton JWT à transmettre dans l'en-tête {@code Authorization: Bearer <jeton>}
     */
    @PostMapping("/login")
    @SecurityRequirements
    @Operation(summary = "Se connecter",
            description = "Vérifie le login et le mot de passe puis retourne un jeton JWT signé, à transmettre "
                    + "ensuite dans l'en-tête `Authorization: Bearer <jeton>`.")
    @ApiResponse(responseCode = "200", description = "Authentification réussie")
    @ApiResponse(responseCode = "400", description = "Login ou mot de passe manquant",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "401", description = "Identifiants invalides",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetail.class)))
    public TokenResponse login(@Valid @RequestBody LoginRequest requete) {
        return authService.authentifier(requete);
    }

    /**
     * Identité portée par le jeton courant.
     *
     * @param jeton jeton JWT de la requête
     * @return le login et les rôles de l'utilisateur
     */
    @GetMapping("/me")
    @Operation(summary = "Utilisateur connecté", description = "Retourne le login et les rôles portés par le jeton.")
    @ApiResponse(responseCode = "200", description = "Utilisateur authentifié")
    @ApiResponse(responseCode = "401", description = "Jeton absent, invalide ou expiré",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetail.class)))
    public UtilisateurConnecteDto utilisateurConnecte(@Parameter(hidden = true) @AuthenticationPrincipal Jwt jeton) {
        return new UtilisateurConnecteDto(jeton.getSubject(), jeton.getClaimAsStringList(JwtService.CLAIM_ROLES));
    }
}
