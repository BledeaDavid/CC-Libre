package fr.cabinetmedical.api.service.impl;

import fr.cabinetmedical.api.dto.MedecinDto;
import fr.cabinetmedical.api.dto.PageResponse;
import fr.cabinetmedical.api.exception.RessourceIntrouvableException;
import fr.cabinetmedical.api.mapper.MedecinMapper;
import fr.cabinetmedical.api.repository.MedecinRepository;
import fr.cabinetmedical.api.service.MedecinService;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Implémentation de la consultation de l'annuaire des médecins (lecture seule).
 */
@Service
@Transactional(readOnly = true)
public class MedecinServiceImpl implements MedecinService {

    private final MedecinRepository medecinRepository;
    private final MedecinMapper medecinMapper;

    /**
     * Crée le service.
     *
     * @param medecinRepository accès aux médecins
     * @param medecinMapper     conversion en DTO
     */
    public MedecinServiceImpl(MedecinRepository medecinRepository, MedecinMapper medecinMapper) {
        this.medecinRepository = medecinRepository;
        this.medecinMapper = medecinMapper;
    }

    @Override
    public PageResponse<MedecinDto> rechercher(String recherche, Pageable pageable) {
        return RechercheParMotCle.rechercher(medecinRepository, recherche, pageable, medecinMapper);
    }

    @Override
    public MedecinDto trouver(String matricule) {
        return medecinRepository.findById(matricule)
                .map(medecinMapper::toDto)
                .orElseThrow(() -> new RessourceIntrouvableException("Médecin", matricule));
    }
}
