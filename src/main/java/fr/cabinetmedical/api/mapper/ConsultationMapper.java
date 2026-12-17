package fr.cabinetmedical.api.mapper;

import fr.cabinetmedical.api.dto.ConsultationDto;
import fr.cabinetmedical.api.entity.Consultation;
import org.springframework.stereotype.Component;

/**
 * Conversion {@link Consultation} vers {@link ConsultationDto}, par composition des
 * convertisseurs de patient et de médecin.
 */
@Component
public class ConsultationMapper implements DtoMapper<Consultation, ConsultationDto> {

    private final PatientMapper patientMapper;
    private final MedecinMapper medecinMapper;

    /**
     * Crée le convertisseur.
     *
     * @param patientMapper convertisseur des patients
     * @param medecinMapper convertisseur des médecins
     */
    public ConsultationMapper(PatientMapper patientMapper, MedecinMapper medecinMapper) {
        this.patientMapper = patientMapper;
        this.medecinMapper = medecinMapper;
    }

    @Override
    public ConsultationDto toDto(Consultation consultation) {
        return new ConsultationDto(
                consultation.getNumero(),
                consultation.getDateConsultation(),
                patientMapper.toDto(consultation.getPatient()),
                medecinMapper.toDto(consultation.getMedecin()));
    }
}
