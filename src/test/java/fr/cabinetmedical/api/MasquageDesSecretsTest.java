package fr.cabinetmedical.api;

import fr.cabinetmedical.api.config.InitialisationProperties;
import fr.cabinetmedical.api.dto.LoginRequest;
import fr.cabinetmedical.api.entity.Role;
import fr.cabinetmedical.api.security.JwtProperties;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Vérifie que les objets portant un secret (mot de passe, clé de signature) ne le divulguent pas
 * lorsqu'ils sont journalisés.
 */
class MasquageDesSecretsTest {

    private static final String SECRET = "Secret-Tres-Confidentiel";

    @Test
    void leMotDePasseSaisiALaConnexionEstMasque() {
        assertThat(new LoginRequest("medecin", SECRET).toString())
                .contains("medecin")
                .doesNotContain(SECRET);
    }

    @Test
    void leSecretDeSignatureDesJetonsEstMasque() {
        assertThat(new JwtProperties(SECRET, Duration.ofHours(1), "cabinet-medical-api").toString())
                .contains("cabinet-medical-api")
                .doesNotContain(SECRET);
    }

    @Test
    void leMotDePasseDesComptesInitiauxEstMasque() {
        assertThat(new InitialisationProperties.Compte("admin", SECRET, Role.ADMIN).toString())
                .contains("admin", "ADMIN")
                .doesNotContain(SECRET);
    }
}
