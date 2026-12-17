package fr.cabinetmedical.api.security;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Tests de la création de la clé de signature des jetons JWT.
 */
class JwtConfigTest {

    @ParameterizedTest
    @NullAndEmptySource
    void sansSecretConfigureUneCleAleatoireDe256BitsEstGeneree(String secret) {
        SecretKey premiere = JwtConfig.creerCle(secret);
        SecretKey seconde = JwtConfig.creerCle(secret);

        assertThat(premiere.getAlgorithm()).isEqualTo("HmacSHA256");
        assertThat(premiere.getEncoded()).hasSize(32).isNotEqualTo(seconde.getEncoded());
    }

    @Test
    void unSecretBase64EstDecode() {
        byte[] octets = "tests-cabinet-medical-api-secret-32-octets".getBytes(StandardCharsets.US_ASCII);

        SecretKey cle = JwtConfig.creerCle(Base64.getEncoder().encodeToString(octets));

        assertThat(cle.getEncoded()).isEqualTo(octets);
        assertThat(cle.getAlgorithm()).isEqualTo("HmacSHA256");
    }

    @Test
    void unSecretDeMoinsDe256BitsEstRefuse() {
        String secretCourt = Base64.getEncoder().encodeToString(new byte[16]);

        assertThatThrownBy(() -> JwtConfig.creerCle(secretCourt))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("256 bits");
    }

    @Test
    void unSecretQuiNEstPasEnBase64EstRefuse() {
        assertThatThrownBy(() -> JwtConfig.creerCle("pas du base64 !"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Base64");
    }
}
