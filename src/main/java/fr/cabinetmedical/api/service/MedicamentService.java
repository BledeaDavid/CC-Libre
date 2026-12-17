package fr.cabinetmedical.api.service;

import fr.cabinetmedical.api.dto.MedicamentDto;
import fr.cabinetmedical.api.dto.PageResponse;
import org.springframework.data.domain.Pageable;

/**
 * Consultation du référentiel des médicaments.
 */
public interface MedicamentService {

    /**
     * Liste paginée des médicaments, avec recherche optionnelle.
     *
     * @param recherche terme recherché dans le libellé ou le code ;
     *                  {@code null} ou vide pour lister tous les médicaments
     * @param pageable  pagination et tri
     * @return la page de médicaments
     */
    PageResponse<MedicamentDto> rechercher(String recherche, Pageable pageable);
}
