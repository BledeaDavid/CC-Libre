package fr.cabinetmedical.api.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

/**
 * Configuration CORS ({@code app.cors.*}) : origines des applications clientes (front-end)
 * autorisées à appeler l'API depuis un navigateur.
 *
 * @param originesAutorisees origines autorisées, par exemple {@code http://localhost:4200}
 */
@ConfigurationProperties(prefix = "app.cors")
public record CorsProperties(List<String> originesAutorisees) {

    /** Copie défensive ; aucune origine autorisée si la propriété est absente. */
    public CorsProperties {
        originesAutorisees = originesAutorisees == null ? List.of() : List.copyOf(originesAutorisees);
    }
}
