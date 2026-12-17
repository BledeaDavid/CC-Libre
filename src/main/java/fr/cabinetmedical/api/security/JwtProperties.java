package fr.cabinetmedical.api.security;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

/**
 * Configuration des jetons JWT ({@code app.security.jwt.*}).
 *
 * @param secret   secret de signature HMAC encodé en Base64 (au moins 256 bits) ; s'il est vide,
 *                 une clé aléatoire est générée au démarrage
 * @param duree    durée de validité des jetons
 * @param emetteur émetteur des jetons (claim {@code iss}), vérifié à la réception
 */
@Validated
@ConfigurationProperties(prefix = "app.security.jwt")
public record JwtProperties(String secret, @NotNull Duration duree, @NotBlank String emetteur) {

    /**
     * Masque le secret pour qu'il n'apparaisse jamais dans les journaux.
     *
     * @return une représentation textuelle sans le secret
     */
    @Override
    public String toString() {
        return "JwtProperties[duree=" + duree + ", emetteur=" + emetteur + "]";
    }
}
