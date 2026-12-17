package fr.cabinetmedical.api.mapper;

import java.util.Collection;
import java.util.List;

/**
 * Contrat générique de conversion d'une entité vers son DTO.
 *
 * @param <E> type de l'entité
 * @param <D> type du DTO
 */
@FunctionalInterface
public interface DtoMapper<E, D> {

    /**
     * Convertit une entité en DTO.
     *
     * @param entite entité à convertir
     * @return le DTO correspondant
     */
    D toDto(E entite);

    /**
     * Convertit une collection d'entités en liste de DTO, en conservant l'ordre d'itération.
     *
     * @param entites entités à convertir
     * @return la liste (non modifiable) des DTO
     */
    default List<D> toDtoList(Collection<? extends E> entites) {
        return entites.stream().map(this::toDto).toList();
    }
}
