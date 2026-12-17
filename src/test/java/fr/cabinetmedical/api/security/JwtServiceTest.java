package fr.cabinetmedical.api.security;

import fr.cabinetmedical.api.dto.TokenResponse;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidationException;

import javax.crypto.SecretKey;
import java.time.Clock;
import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Tests de l'émission des jetons par {@link JwtService} et de leur vérification par le décodeur configuré
 * dans {@link JwtConfig} (signature, émetteur, expiration).
 */
class JwtServiceTest {

    private static final String SECRET = "dGVzdHMtY2FiaW5ldC1tZWRpY2FsLWFwaS1zZWNyZXQtMzItb2N0ZXRz";
    private static final String AUTRE_SECRET = "YXV0cmUtc2VjcmV0LXBvdXItdGVzdGVyLXVuZS1tYXV2YWlzZS1jbGU=";
    private static final String EMETTEUR = "cabinet-medical-api";

    private final JwtConfig config = new JwtConfig();
    private final JwtProperties proprietes = new JwtProperties(SECRET, Duration.ofMinutes(30), EMETTEUR);
    private final SecretKey cle = JwtConfig.creerCle(SECRET);
    private final JwtDecoder decodeur = config.jwtDecoder(cle, proprietes);

    private final Authentication medecin = UsernamePasswordAuthenticationToken.authenticated("medecin", null,
            List.of(new SimpleGrantedAuthority("ROLE_MEDECIN"), new SimpleGrantedAuthority("SCOPE_lecture")));

    @Test
    void leJetonPorteLeSujetLesRolesLEmetteurEtLaDureeDeValidite() {
        TokenResponse reponse = emettre(cle, proprietes, Clock.systemUTC());

        assertThat(reponse.tokenType()).isEqualTo("Bearer");
        assertThat(reponse.expiresIn()).isEqualTo(1800);
        Jwt jeton = decodeur.decode(reponse.accessToken());
        assertThat(jeton.getSubject()).isEqualTo("medecin");
        assertThat(jeton.getClaimAsStringList(JwtService.CLAIM_ROLES)).containsExactly("MEDECIN");
        assertThat(jeton.getClaimAsString("iss")).isEqualTo(EMETTEUR);
        assertThat(Duration.between(jeton.getIssuedAt(), jeton.getExpiresAt())).isEqualTo(Duration.ofMinutes(30));
    }

    @Test
    void unJetonSigneAvecUneAutreCleEstRejete() {
        String jeton = emettre(JwtConfig.creerCle(AUTRE_SECRET), proprietes, Clock.systemUTC()).accessToken();

        assertThatThrownBy(() -> decodeur.decode(jeton)).isInstanceOf(BadJwtException.class);
    }

    @Test
    void unJetonDUnAutreEmetteurEstRejete() {
        JwtProperties autreEmetteur = new JwtProperties(SECRET, Duration.ofMinutes(30), "autre-application");
        String jeton = emettre(cle, autreEmetteur, Clock.systemUTC()).accessToken();

        assertThatThrownBy(() -> decodeur.decode(jeton)).isInstanceOf(JwtValidationException.class);
    }

    @Test
    void unJetonExpireEstRejete() {
        Clock ilYADeuxHeures = Clock.offset(Clock.systemUTC(), Duration.ofHours(-2));
        String jeton = emettre(cle, proprietes, ilYADeuxHeures).accessToken();

        assertThatThrownBy(() -> decodeur.decode(jeton))
                .isInstanceOf(JwtValidationException.class)
                .hasMessageContaining("expired");
    }

    private TokenResponse emettre(SecretKey cleSignature, JwtProperties configuration, Clock horloge) {
        return new JwtService(config.jwtEncoder(cleSignature), configuration, horloge).genererJeton(medecin);
    }
}
