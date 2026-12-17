package fr.cabinetmedical.api.service.impl;

import fr.cabinetmedical.api.dto.MedicamentDto;
import fr.cabinetmedical.api.dto.PageResponse;
import fr.cabinetmedical.api.mapper.MedicamentMapper;
import fr.cabinetmedical.api.repository.MedicamentRepository;
import fr.cabinetmedical.api.service.MedicamentService;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Implémentation de la consultation du référentiel des médicaments (lecture seule).
 */
@Service
@Transactional(readOnly = true)
public class MedicamentServiceImpl implements MedicamentService {

    private final MedicamentRepository medicamentRepository;
    private final MedicamentMapper medicamentMapper;

    /**
     * Crée le service.
     *
     * @param medicamentRepository accès aux médicaments
     * @param medicamentMapper     conversion en DTO
     */
    public MedicamentServiceImpl(MedicamentRepository medicamentRepository, MedicamentMapper medicamentMapper) {
        this.medicamentRepository = medicamentRepository;
        this.medicamentMapper = medicamentMapper;
    }

    @Override
    public PageResponse<MedicamentDto> rechercher(String recherche, Pageable pageable) {
        return RechercheParMotCle.rechercher(medicamentRepository, recherche, pageable, medicamentMapper);
    }
}
