package fr.cabinetmedical.api.mapper;

import fr.cabinetmedical.api.dto.MedecinDto;
import fr.cabinetmedical.api.entity.Medecin;
import org.springframework.stereotype.Component;

/**
 * Conversion {@link Medecin} vers {@link MedecinDto}.
 */
@Component
public class MedecinMapper implements DtoMapper<Medecin, MedecinDto> {

    @Override
    public MedecinDto toDto(Medecin medecin) {
        return new MedecinDto(medecin.getMatricule(), medecin.getNom());
    }
}
