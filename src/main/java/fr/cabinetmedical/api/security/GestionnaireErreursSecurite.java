package fr.cabinetmedical.api.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import fr.cabinetmedical.api.exception.GestionnaireExceptions;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.server.resource.web.BearerTokenAuthenticationEntryPoint;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Instant;

/**
 * Réponses d'erreur de la chaîne de filtres de sécurité, au même format <em>Problem Details</em>
 * que le reste de l'API.
 * <ul>
 *   <li>{@code 401 Unauthorized} : jeton absent, invalide ou expiré (avec l'en-tête
 *       {@code WWW-Authenticate} prévu par la RFC 6750) ;</li>
 *   <li>{@code 403 Forbidden} : droits insuffisants.</li>
 * </ul>
 */
@Component
public class GestionnaireErreursSecurite implements AuthenticationEntryPoint, AccessDeniedHandler {

    private final ObjectMapper objectMapper;
    private final AuthenticationEntryPoint pointEntreeBearer = new BearerTokenAuthenticationEntryPoint();

    /**
     * Crée le gestionnaire.
     *
     * @param objectMapper sérialiseur JSON de l'application
     */
    public GestionnaireErreursSecurite(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public void commence(HttpServletRequest requete, HttpServletResponse reponse,
                         AuthenticationException exception) throws IOException, ServletException {
        // Positionne le statut et l'en-tête WWW-Authenticate normalisés (error="invalid_token"...)
        pointEntreeBearer.commence(requete, reponse, exception);
        HttpStatus statut = HttpStatus.resolve(reponse.getStatus());
        ecrire(requete, reponse, statut != null ? statut : HttpStatus.UNAUTHORIZED, "Authentification requise",
                "Jeton d'accès absent, invalide ou expiré : connectez-vous via POST /api/auth/login.");
    }

    @Override
    public void handle(HttpServletRequest requete, HttpServletResponse reponse,
                       AccessDeniedException exception) throws IOException {
        ecrire(requete, reponse, HttpStatus.FORBIDDEN, "Accès refusé",
                "Vos droits ne permettent pas d'effectuer cette opération.");
    }

    private void ecrire(HttpServletRequest requete, HttpServletResponse reponse, HttpStatus statut,
                        String titre, String detail) throws IOException {
        ProblemDetail probleme = ProblemDetail.forStatusAndDetail(statut, detail);
        probleme.setTitle(titre);
        probleme.setInstance(URI.create(requete.getRequestURI()));
        probleme.setProperty(GestionnaireExceptions.PROPRIETE_HORODATAGE, Instant.now());
        reponse.setStatus(statut.value());
        reponse.setCharacterEncoding(StandardCharsets.UTF_8.name());
        reponse.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        objectMapper.writeValue(reponse.getOutputStream(), probleme);
    }
}
