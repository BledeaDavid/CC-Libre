package fr.cabinetmedical.api.mapper;

import fr.cabinetmedical.api.dto.MedicamentDto;
import fr.cabinetmedical.api.entity.Medicament;
import org.springframework.stereotype.Component;

/**
 * Conversion {@link Medicament} vers {@link MedicamentDto}.
 */
@Component
public class MedicamentMapper implements DtoMapper<Medicament, MedicamentDto> {

    @Override
    public MedicamentDto toDto(Medicament medicament) {
        return new MedicamentDto(medicament.getCode(), medicament.getLibelle());
    }
}
