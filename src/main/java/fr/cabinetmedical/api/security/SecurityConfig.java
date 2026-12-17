package fr.cabinetmedical.api.security;

import fr.cabinetmedical.api.config.CorsProperties;
import fr.cabinetmedical.api.entity.Role;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.security.access.hierarchicalroles.RoleHierarchy;
import org.springframework.security.access.hierarchicalroles.RoleHierarchyImpl;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.time.Duration;
import java.util.List;

/**
 * Configuration de Spring Security.
 * <ul>
 *   <li>URL publiques : connexion, documentation OpenAPI / Swagger UI, état de santé ;</li>
 *   <li>toutes les autres requêtes exigent un jeton JWT valide ;</li>
 *   <li>autorisations fines par rôle via {@code @PreAuthorize} (sécurité des méthodes activée),
 *       avec la hiérarchie {@code ADMIN > MEDECIN > SECRETAIRE}.</li>
 * </ul>
 */
@Configuration(proxyBeanMethods = false)
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    /** URL accessibles sans authentification (en plus de la connexion). */
    private static final String[] URLS_PUBLIQUES = {
            "/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html",
            "/actuator/health/**", "/actuator/info", "/error"
    };

    /** En-tête de corrélation des requêtes, autorisé et exposé en CORS. */
    private static final String EN_TETE_ID_REQUETE = "X-Request-Id";

    /**
     * Chaîne de filtres de sécurité.
     *
     * @param http                 configuration HTTP de Spring Security
     * @param gestionnaireErreurs  réponses 401 / 403 au format Problem Details
     * @param convertisseurJwt     conversion du jeton en authentification (rôles)
     * @return la chaîne de filtres
     * @throws Exception en cas d'erreur de configuration
     */
    @Bean
    public SecurityFilterChain chaineFiltresSecurite(HttpSecurity http,
                                                     GestionnaireErreursSecurite gestionnaireErreurs,
                                                     JwtAuthenticationConverter convertisseurJwt) throws Exception {
        http
                // API sans état authentifiée par jeton « Bearer » transmis explicitement dans l'en-tête
                // Authorization : aucun cookie de session n'existe, le navigateur ne peut donc pas joindre
                // d'authentification à une requête forgée par un site tiers. La protection CSRF est sans objet.
                .csrf(AbstractHttpConfigurer::disable)
                .cors(Customizer.withDefaults())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .authorizeHttpRequests(autorisations -> autorisations
                        .requestMatchers(HttpMethod.POST, "/api/auth/login").permitAll()
                        .requestMatchers(URLS_PUBLIQUES).permitAll()
                        .anyRequest().authenticated())
                .oauth2ResourceServer(serveurRessources -> serveurRessources
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(convertisseurJwt))
                        .authenticationEntryPoint(gestionnaireErreurs)
                        .accessDeniedHandler(gestionnaireErreurs))
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint(gestionnaireErreurs)
                        .accessDeniedHandler(gestionnaireErreurs));
        return http.build();
    }

    /**
     * Conversion d'un jeton validé en authentification : le claim {@value JwtService#CLAIM_ROLES}
     * devient la liste des autorités {@code ROLE_xxx}.
     *
     * @return le convertisseur
     */
    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtGrantedAuthoritiesConverter autorites = new JwtGrantedAuthoritiesConverter();
        autorites.setAuthoritiesClaimName(JwtService.CLAIM_ROLES);
        autorites.setAuthorityPrefix(JwtService.PREFIXE_ROLE);
        JwtAuthenticationConverter convertisseur = new JwtAuthenticationConverter();
        convertisseur.setJwtGrantedAuthoritiesConverter(autorites);
        return convertisseur;
    }

    /**
     * Hiérarchie des rôles : un administrateur a les droits d'un médecin, qui a ceux d'une secrétaire.
     *
     * @return la hiérarchie des rôles, prise en compte par {@code @PreAuthorize}
     */
    @Bean
    public static RoleHierarchy roleHierarchy() {
        return RoleHierarchyImpl.withDefaultRolePrefix()
                .role(Role.ADMIN.name()).implies(Role.MEDECIN.name())
                .role(Role.MEDECIN.name()).implies(Role.SECRETAIRE.name())
                .build();
    }

    /**
     * Politique CORS appliquée à l'API : origines configurables ({@code app.cors.origines-autorisees}),
     * sans cookies (le jeton circule dans l'en-tête Authorization).
     *
     * @param proprietes configuration CORS
     * @return la source de configuration CORS
     */
    @Bean
    public CorsConfigurationSource corsConfigurationSource(CorsProperties proprietes) {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(proprietes.originesAutorisees());
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(List.of(HttpHeaders.AUTHORIZATION, HttpHeaders.CONTENT_TYPE,
                HttpHeaders.ACCEPT, EN_TETE_ID_REQUETE));
        configuration.setExposedHeaders(List.of(HttpHeaders.LOCATION, HttpHeaders.CONTENT_DISPOSITION,
                EN_TETE_ID_REQUETE));
        configuration.setAllowCredentials(false);
        configuration.setMaxAge(Duration.ofHours(1));
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", configuration);
        return source;
    }
}
