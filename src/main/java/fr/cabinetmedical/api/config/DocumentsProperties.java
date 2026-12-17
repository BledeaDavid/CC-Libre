package fr.cabinetmedical.api.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Configuration des documents joints aux consultations ({@code app.documents.*}).
 *
 * @param typesAutorises types MIME acceptés pour les documents joints
 */
@ConfigurationProperties(prefix = "app.documents")
public record DocumentsProperties(Set<String> typesAutorises) {

    /** Normalise les types autorisés (minuscules) ; aucun type accepté si la propriété est absente. */
    public DocumentsProperties {
        typesAutorises = typesAutorises == null ? Set.of() : typesAutorises.stream()
                .map(type -> type.strip().toLowerCase(Locale.ROOT))
                .collect(Collectors.toUnmodifiableSet());
    }

    /**
     * Indique si un type MIME (sans paramètres) est autorisé.
     *
     * @param typeMime type MIME, par exemple {@code application/pdf}
     * @return {@code true} si le type est accepté
     */
    public boolean autorise(String typeMime) {
        return typeMime != null && typesAutorises.contains(typeMime.toLowerCase(Locale.ROOT));
    }
}
