package fr.cabinetmedical.api.service.impl;

import fr.cabinetmedical.api.dto.PageResponse;
import fr.cabinetmedical.api.mapper.DtoMapper;
import fr.cabinetmedical.api.repository.RechercheParMotCleRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.util.StringUtils;

/**
 * Algorithme générique de recherche paginée, partagé par les référentiels (patients, médecins,
 * médicaments) : sans mot-clé, tous les éléments sont listés ; sinon la recherche propre au
 * référentiel est appliquée. Le résultat est converti en page de DTO.
 */
final class RechercheParMotCle {

    private RechercheParMotCle() {
    }

    /**
     * Exécute une recherche paginée optionnelle.
     *
     * @param repository référentiel interrogé
     * @param motCle     terme recherché ; {@code null} ou vide pour tout lister
     * @param pageable   pagination et tri
     * @param mapper     conversion entité vers DTO
     * @param <E>        type des entités
     * @param <D>        type des DTO
     * @return la page de DTO
     */
    static <E, D> PageResponse<D> rechercher(RechercheParMotCleRepository<E, ?> repository, String motCle,
                                             Pageable pageable, DtoMapper<? super E, D> mapper) {
        Page<E> page = StringUtils.hasText(motCle)
                ? repository.rechercher(motCle.strip(), pageable)
                : repository.findAll(pageable);
        return PageResponse.of(page, mapper::toDto);
    }
}
