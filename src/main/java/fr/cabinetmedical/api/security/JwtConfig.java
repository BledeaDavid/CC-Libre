package fr.cabinetmedical.api.security;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.util.StringUtils;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Encodage et décodage des jetons JWT, signés en HMAC-SHA256 avec une clé secrète partagée.
 * <p>
 * Le décodeur vérifie la signature, les dates de validité ({@code exp}, {@code nbf}) et l'émetteur
 * ({@code iss}) de chaque jeton reçu.
 * </p>
 */
@Configuration(proxyBeanMethods = false)
public class JwtConfig {

    /** Algorithme JCA associé à la signature HS256. */
    static final String ALGORITHME_HMAC = "HmacSHA256";

    /** Taille minimale de la clé HS256 : 256 bits. */
    static final int TAILLE_MIN_CLE_OCTETS = 32;

    private static final Logger LOG = LoggerFactory.getLogger(JwtConfig.class);

    /** Générateur aléatoire cryptographique, créé une seule fois et réutilisé (il est thread-safe). */
    private static final SecureRandom GENERATEUR_ALEATOIRE = new SecureRandom();

    /**
     * Clé de signature des jetons.
     *
     * @param proprietes configuration JWT
     * @return la clé secrète HMAC
     */
    @Bean
    public SecretKey cleSignatureJwt(JwtProperties proprietes) {
        return creerCle(proprietes.secret());
    }

    /**
     * Encodeur de jetons, utilisé lors de la connexion.
     *
     * @param cleSignatureJwt clé de signature
     * @return l'encodeur JWT
     */
    @Bean
    public JwtEncoder jwtEncoder(SecretKey cleSignatureJwt) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(cleSignatureJwt));
    }

    /**
     * Décodeur de jetons, utilisé pour authentifier chaque requête.
     *
     * @param cleSignatureJwt clé de signature
     * @param proprietes      configuration JWT
     * @return le décodeur JWT
     */
    @Bean
    public JwtDecoder jwtDecoder(SecretKey cleSignatureJwt, JwtProperties proprietes) {
        NimbusJwtDecoder decodeur = NimbusJwtDecoder.withSecretKey(cleSignatureJwt)
                .macAlgorithm(MacAlgorithm.HS256)
                .build();
        decodeur.setJwtValidator(JwtValidators.createDefaultWithIssuer(proprietes.emetteur()));
        return decodeur;
    }

    /**
     * Construit la clé HMAC à partir du secret configuré, ou génère une clé aléatoire s'il est absent.
     *
     * @param secretBase64 secret encodé en Base64, éventuellement vide
     * @return la clé secrète
     * @throws IllegalStateException si le secret n'est pas du Base64 valide ou est trop court
     */
    static SecretKey creerCle(String secretBase64) {
        if (!StringUtils.hasText(secretBase64)) {
            LOG.warn("Aucun secret JWT configuré (app.security.jwt.secret / CABINET_JWT_SECRET) : une clé aléatoire "
                    + "est générée, les jetons seront invalidés au prochain redémarrage.");
            byte[] cle = new byte[TAILLE_MIN_CLE_OCTETS];
            GENERATEUR_ALEATOIRE.nextBytes(cle);
            return new SecretKeySpec(cle, ALGORITHME_HMAC);
        }
        byte[] cle;
        try {
            cle = Base64.getDecoder().decode(secretBase64.strip());
        } catch (IllegalArgumentException e) {
            throw new IllegalStateException("Le secret JWT (app.security.jwt.secret) doit être encodé en Base64", e);
        }
        if (cle.length < TAILLE_MIN_CLE_OCTETS) {
            throw new IllegalStateException("Le secret JWT doit comporter au moins 256 bits (32 octets)");
        }
        return new SecretKeySpec(cle, ALGORITHME_HMAC);
    }
}
