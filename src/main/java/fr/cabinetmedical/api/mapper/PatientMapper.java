package fr.cabinetmedical.api.mapper;

import fr.cabinetmedical.api.dto.PatientDto;
import fr.cabinetmedical.api.entity.Patient;
import org.springframework.stereotype.Component;

/**
 * Conversion {@link Patient} vers {@link PatientDto}.
 */
@Component
public class PatientMapper implements DtoMapper<Patient, PatientDto> {

    @Override
    public PatientDto toDto(Patient patient) {
        return new PatientDto(patient.getNumeroSecuriteSociale(), patient.getNom());
    }
}
