package fr.cabinetmedical.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Identifiants de connexion.
 *
 * @param login      identifiant de connexion
 * @param motDePasse mot de passe
 */
@Schema(description = "Identifiants de connexion")
public record LoginRequest(
        @Schema(description = "Identifiant de connexion", example = "medecin")
        @NotBlank(message = "Le login est obligatoire")
        @Size(max = 50, message = "Le login comporte au plus 50 caractères")
        String login,

        @Schema(description = "Mot de passe", example = "medecin123", format = "password")
        @NotBlank(message = "Le mot de passe est obligatoire")
        @Size(max = 100, message = "Le mot de passe comporte au plus 100 caractères")
        String motDePasse) {

    /**
     * Masque le mot de passe pour qu'il n'apparaisse jamais dans les journaux.
     *
     * @return une représentation textuelle sans le mot de passe
     */
    @Override
    public String toString() {
        return "LoginRequest[login=" + login + ", motDePasse=****]";
    }
}
