package fr.cabinetmedical.api.service.impl;

import fr.cabinetmedical.api.dto.PageResponse;
import fr.cabinetmedical.api.dto.PatientDto;
import fr.cabinetmedical.api.exception.RessourceIntrouvableException;
import fr.cabinetmedical.api.mapper.PatientMapper;
import fr.cabinetmedical.api.repository.PatientRepository;
import fr.cabinetmedical.api.service.PatientService;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Implémentation de la consultation de l'annuaire des patients (lecture seule).
 */
@Service
@Transactional(readOnly = true)
public class PatientServiceImpl implements PatientService {

    private final PatientRepository patientRepository;
    private final PatientMapper patientMapper;

    /**
     * Crée le service.
     *
     * @param patientRepository accès aux patients
     * @param patientMapper     conversion en DTO
     */
    public PatientServiceImpl(PatientRepository patientRepository, PatientMapper patientMapper) {
        this.patientRepository = patientRepository;
        this.patientMapper = patientMapper;
    }

    @Override
    public PageResponse<PatientDto> rechercher(String recherche, Pageable pageable) {
        return RechercheParMotCle.rechercher(patientRepository, recherche, pageable, patientMapper);
    }

    @Override
    public PatientDto trouver(String numeroSecuriteSociale) {
        return patientRepository.findById(numeroSecuriteSociale)
                .map(patientMapper::toDto)
                .orElseThrow(() -> new RessourceIntrouvableException("Patient", numeroSecuriteSociale));
    }
}
