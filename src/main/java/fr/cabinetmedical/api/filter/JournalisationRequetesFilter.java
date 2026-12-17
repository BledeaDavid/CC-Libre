package fr.cabinetmedical.api.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

/**
 * Journalisation et corrélation des requêtes HTTP.
 * <p>
 * Pour chaque requête : un identifiant de corrélation est repris de l'en-tête
 * {@value #EN_TETE_ID_REQUETE} (s'il est valide) ou généré ; il est placé dans le MDC sous la clé
 * {@value #CLE_MDC} pour apparaître dans toutes les lignes de log, et renvoyé dans la réponse.
 * À la fin du traitement, la méthode, l'URI, le statut et la durée sont tracés.
 * </p>
 * <p>Le corps des requêtes n'est jamais journalisé (mots de passe, données de santé).</p>
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class JournalisationRequetesFilter extends OncePerRequestFilter {

    /** En-tête HTTP portant l'identifiant de corrélation. */
    public static final String EN_TETE_ID_REQUETE = "X-Request-Id";

    /** Clé du MDC (Mapped Diagnostic Context) utilisée dans le format des logs. */
    public static final String CLE_MDC = "requestId";

    private static final Logger LOG = LoggerFactory.getLogger(JournalisationRequetesFilter.class);

    /** Identifiants acceptés depuis le client (protège les logs contre l'injection). */
    private static final Pattern ID_VALIDE = Pattern.compile("[A-Za-z0-9-]{1,64}");

    @Override
    protected void doFilterInternal(HttpServletRequest requete, HttpServletResponse reponse, FilterChain chaine)
            throws ServletException, IOException {
        String idRequete = identifiantRequete(requete);
        long debut = System.nanoTime();
        MDC.put(CLE_MDC, idRequete);
        reponse.setHeader(EN_TETE_ID_REQUETE, idRequete);
        try {
            chaine.doFilter(requete, reponse);
        } finally {
            long dureeMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - debut);
            LOG.info("{} {} -> {} ({} ms)", requete.getMethod(), requete.getRequestURI(), reponse.getStatus(), dureeMs);
            MDC.remove(CLE_MDC);
        }
    }

    /**
     * Les ressources statiques de la documentation ne sont pas journalisées.
     */
    @Override
    protected boolean shouldNotFilter(HttpServletRequest requete) {
        String chemin = requete.getRequestURI();
        return chemin.startsWith("/swagger-ui") || chemin.startsWith("/v3/api-docs");
    }

    private static String identifiantRequete(HttpServletRequest requete) {
        String recu = requete.getHeader(EN_TETE_ID_REQUETE);
        return recu != null && ID_VALIDE.matcher(recu).matches() ? recu : UUID.randomUUID().toString();
    }
}
