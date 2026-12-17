package fr.cabinetmedical.api.security;

import fr.cabinetmedical.api.dto.TokenResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

/**
 * Émission des jetons JWT après une authentification réussie.
 * <p>
 * Le jeton contient : l'émetteur ({@code iss}), le login ({@code sub}), les dates d'émission et
 * d'expiration ({@code iat}, {@code exp}) et les rôles de l'utilisateur (claim {@value #CLAIM_ROLES}).
 * </p>
 */
@Service
public class JwtService {

    /** Nom du claim portant les rôles de l'utilisateur. */
    public static final String CLAIM_ROLES = "roles";

    /** Type de jeton retourné au client. */
    public static final String TYPE_JETON = "Bearer";

    /** Préfixe des autorités Spring Security correspondant à des rôles. */
    static final String PREFIXE_ROLE = "ROLE_";

    private final JwtEncoder jwtEncoder;
    private final JwtProperties proprietes;
    private final Clock horloge;

    /**
     * Crée le service.
     *
     * @param jwtEncoder encodeur de jetons
     * @param proprietes configuration JWT
     * @param horloge    horloge de l'application
     */
    public JwtService(JwtEncoder jwtEncoder, JwtProperties proprietes, Clock horloge) {
        this.jwtEncoder = jwtEncoder;
        this.proprietes = proprietes;
        this.horloge = horloge;
    }

    /**
     * Génère un jeton pour un utilisateur authentifié.
     *
     * @param authentification résultat de l'authentification
     * @return le jeton et sa durée de validité
     */
    public TokenResponse genererJeton(Authentication authentification) {
        Instant maintenant = horloge.instant();
        List<String> roles = authentification.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(autorite -> autorite.startsWith(PREFIXE_ROLE))
                .map(autorite -> autorite.substring(PREFIXE_ROLE.length()))
                .toList();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(proprietes.emetteur())
                .issuedAt(maintenant)
                .expiresAt(maintenant.plus(proprietes.duree()))
                .subject(authentification.getName())
                .claim(CLAIM_ROLES, roles)
                .build();
        JwsHeader entete = JwsHeader.with(MacAlgorithm.HS256).build();
        String jeton = jwtEncoder.encode(JwtEncoderParameters.from(entete, claims)).getTokenValue();
        return new TokenResponse(jeton, TYPE_JETON, proprietes.duree().toSeconds());
    }
}
