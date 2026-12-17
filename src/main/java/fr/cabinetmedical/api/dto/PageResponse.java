package fr.cabinetmedical.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.data.domain.Page;

import java.util.List;
import java.util.function.Function;

/**
 * Enveloppe générique d'une page de résultats, indépendante de l'implémentation Spring Data.
 *
 * @param content       éléments de la page courante
 * @param page          numéro de la page (à partir de 0)
 * @param size          taille de page demandée
 * @param totalElements nombre total d'éléments
 * @param totalPages    nombre total de pages
 * @param first         {@code true} s'il s'agit de la première page
 * @param last          {@code true} s'il s'agit de la dernière page
 * @param <T>           type des éléments
 */
@Schema(description = "Page de résultats")
public record PageResponse<T>(
        @Schema(description = "Éléments de la page courante") List<T> content,
        @Schema(description = "Numéro de la page (à partir de 0)", example = "0") int page,
        @Schema(description = "Taille de page demandée", example = "20") int size,
        @Schema(description = "Nombre total d'éléments", example = "42") long totalElements,
        @Schema(description = "Nombre total de pages", example = "3") int totalPages,
        @Schema(description = "Première page ?") boolean first,
        @Schema(description = "Dernière page ?") boolean last) {

    /** Copie défensive de la liste des éléments. */
    public PageResponse {
        content = List.copyOf(content);
    }

    /**
     * Construit une page de DTO à partir d'une page d'entités.
     *
     * @param page    page d'entités issue d'un repository
     * @param mapper  fonction de conversion entité vers DTO
     * @param <E>     type des entités
     * @param <T>     type des DTO
     * @return la page de DTO
     */
    public static <E, T> PageResponse<T> of(Page<E> page, Function<? super E, T> mapper) {
        List<T> elements = page.getContent().stream().map(mapper).toList();
        return new PageResponse<>(elements, page.getNumber(), page.getSize(), page.getTotalElements(),
                page.getTotalPages(), page.isFirst(), page.isLast());
    }
}
