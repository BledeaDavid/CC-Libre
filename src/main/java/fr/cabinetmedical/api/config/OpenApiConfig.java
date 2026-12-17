package fr.cabinetmedical.api.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Documentation OpenAPI 3 de l'API, générée par springdoc.
 * <ul>
 *   <li>Swagger UI : {@code /swagger-ui.html} ;</li>
 *   <li>Spécification JSON : {@code /v3/api-docs}.</li>
 * </ul>
 * Le schéma de sécurité « bearer JWT » active le bouton <em>Authorize</em> de Swagger UI.
 */
@Configuration(proxyBeanMethods = false)
public class OpenApiConfig {

    /** Nom du schéma de sécurité déclaré dans la spécification. */
    public static final String SCHEMA_SECURITE = "bearerAuth";

    /**
     * Description générale de l'API.
     *
     * @param version version de l'application
     * @return la définition OpenAPI
     */
    @Bean
    public OpenAPI documentationApi(@Value("${info.application.version:1.0.0}") String version) {
        return new OpenAPI()
                .info(new Info()
                        .title("API Cabinet médical")
                        .version(version)
                        .description("""
                                API REST de gestion des consultations d'un cabinet médical : patients, médecins, \
                                planning des consultations, prescriptions de médicaments et documents joints.

                                **Authentification** : obtenir un jeton via `POST /api/auth/login`, \
                                puis cliquer sur **Authorize** et coller le jeton.

                                **Comptes de démonstration** : `admin / admin123`, `medecin / medecin123`, \
                                `secretaire / secretaire123`.

                                **Erreurs** : format *Problem Details* (RFC 9457, `application/problem+json`)."""))
                .components(new Components().addSecuritySchemes(SCHEMA_SECURITE, new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")
                        .description("Jeton obtenu via POST /api/auth/login")))
                .addSecurityItem(new SecurityRequirement().addList(SCHEMA_SECURITE));
    }
}
