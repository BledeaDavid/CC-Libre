package fr.cabinetmedical.api.mapper;

import fr.cabinetmedical.api.dto.PrescriptionDto;
import fr.cabinetmedical.api.entity.Prescription;
import org.springframework.stereotype.Component;

/**
 * Conversion {@link Prescription} vers {@link PrescriptionDto}.
 */
@Component
public class PrescriptionMapper implements DtoMapper<Prescription, PrescriptionDto> {

    @Override
    public PrescriptionDto toDto(Prescription prescription) {
        return new PrescriptionDto(
                prescription.getCodeMedicament(),
                prescription.getMedicament().getLibelle(),
                prescription.getNombrePrises());
    }
}
