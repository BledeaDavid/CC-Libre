package fr.cabinetmedical.api.service.impl;

import fr.cabinetmedical.api.dto.ConsultationDto;
import fr.cabinetmedical.api.dto.ConsultationRequest;
import fr.cabinetmedical.api.dto.PageResponse;
import fr.cabinetmedical.api.entity.Consultation;
import fr.cabinetmedical.api.entity.DocumentConsultation;
import fr.cabinetmedical.api.entity.Medecin;
import fr.cabinetmedical.api.entity.Patient;
import fr.cabinetmedical.api.exception.ConflitException;
import fr.cabinetmedical.api.exception.RessourceIntrouvableException;
import fr.cabinetmedical.api.mapper.ConsultationMapper;
import fr.cabinetmedical.api.repository.ConsultationRepository;
import fr.cabinetmedical.api.repository.DocumentConsultationRepository;
import fr.cabinetmedical.api.repository.MedecinRepository;
import fr.cabinetmedical.api.repository.PatientRepository;
import fr.cabinetmedical.api.service.ConsultationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Implémentation de la gestion des consultations.
 * <p>
 * Les règles propres à une consultation (date future, consultation passée non modifiable) sont
 * déléguées à l'entité {@link Consultation} ; le service vérifie les règles qui nécessitent
 * l'accès aux données (existence du patient et du médecin, disponibilité du médecin).
 * </p>
 */
@Service
@Transactional
public class ConsultationServiceImpl implements ConsultationService {

    private static final Logger LOG = LoggerFactory.getLogger(ConsultationServiceImpl.class);
    private static final String CONSULTATION = "Consultation";
    private static final DateTimeFormatter FORMAT_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy 'à' HH:mm");

    private final ConsultationRepository consultationRepository;
    private final PatientRepository patientRepository;
    private final MedecinRepository medecinRepository;
    private final DocumentConsultationRepository documentRepository;
    private final ConsultationMapper consultationMapper;
    private final Clock horloge;

    /**
     * Crée le service.
     *
     * @param consultationRepository accès aux consultations
     * @param patientRepository      accès aux patients
     * @param medecinRepository      accès aux médecins
     * @param documentRepository     accès aux documents joints
     * @param consultationMapper     conversion en DTO
     * @param horloge                horloge de l'application
     */
    public ConsultationServiceImpl(ConsultationRepository consultationRepository,
                                   PatientRepository patientRepository,
                                   MedecinRepository medecinRepository,
                                   DocumentConsultationRepository documentRepository,
                                   ConsultationMapper consultationMapper,
                                   Clock horloge) {
        this.consultationRepository = consultationRepository;
        this.patientRepository = patientRepository;
        this.medecinRepository = medecinRepository;
        this.documentRepository = documentRepository;
        this.consultationMapper = consultationMapper;
        this.horloge = horloge;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<ConsultationDto> listerParPatient(String numeroSecuriteSociale, Pageable pageable) {
        if (!patientRepository.existsById(numeroSecuriteSociale)) {
            throw new RessourceIntrouvableException("Patient", numeroSecuriteSociale);
        }
        return PageResponse.of(
                consultationRepository.findByPatientNumeroSecuriteSociale(numeroSecuriteSociale, pageable),
                consultationMapper::toDto);
    }

    @Override
    @Transactional(readOnly = true)
    public ConsultationDto trouver(Long numero) {
        return consultationMapper.toDto(chargerAvecParticipants(numero));
    }

    @Override
    public ConsultationDto programmer(ConsultationRequest requete) {
        Patient patient = chargerPatient(requete.numeroSecuriteSociale());
        Medecin medecin = chargerMedecin(requete.matriculeMedecin());
        Consultation consultation = Consultation.programmer(requete.dateConsultation(), patient, medecin, maintenant());
        verifierCreneauLibre(consultation);
        Consultation enregistree = consultationRepository.save(consultation);
        LOG.info("Consultation n°{} programmée le {} avec le médecin {}",
                enregistree.getNumero(), enregistree.getDateConsultation(), medecin.getMatricule());
        return consultationMapper.toDto(enregistree);
    }

    @Override
    public ConsultationDto modifier(Long numero, ConsultationRequest requete) {
        Consultation consultation = chargerAvecParticipants(numero);
        Patient patient = chargerPatient(requete.numeroSecuriteSociale());
        Medecin medecin = chargerMedecin(requete.matriculeMedecin());
        consultation.replanifier(requete.dateConsultation(), patient, medecin, maintenant());
        verifierCreneauLibre(consultation);
        LOG.info("Consultation n°{} modifiée : le {} avec le médecin {}",
                numero, consultation.getDateConsultation(), medecin.getMatricule());
        return consultationMapper.toDto(consultation);
    }

    @Override
    public void supprimer(Long numero) {
        Consultation consultation = consultationRepository.findById(numero)
                .orElseThrow(() -> new RessourceIntrouvableException(CONSULTATION, numero));
        consultation.verifierSupprimable(maintenant());
        List<DocumentConsultation> documents =
                documentRepository.findByConsultationNumeroOrderByDateAjoutAscIdAsc(numero);
        // Chaque document est supprimé avec son contenu (cascade), avant la consultation qu'il référence
        documentRepository.deleteAll(documents);
        consultationRepository.delete(consultation);
        LOG.info("Consultation n°{} supprimée avec {} document(s) joint(s)", numero, documents.size());
    }

    private void verifierCreneauLibre(Consultation consultation) {
        String matricule = consultation.getMedecin().getMatricule();
        LocalDateTime date = consultation.getDateConsultation();
        boolean occupe = consultation.getNumero() == null
                ? consultationRepository.existsByMedecinMatriculeAndDateConsultation(matricule, date)
                : consultationRepository.existsByMedecinMatriculeAndDateConsultationAndNumeroNot(
                        matricule, date, consultation.getNumero());
        if (occupe) {
            throw new ConflitException("Le médecin %s a déjà une consultation le %s"
                    .formatted(matricule, date.format(FORMAT_DATE)));
        }
    }

    private Consultation chargerAvecParticipants(Long numero) {
        return consultationRepository.findWithPatientAndMedecinByNumero(numero)
                .orElseThrow(() -> new RessourceIntrouvableException(CONSULTATION, numero));
    }

    private Patient chargerPatient(String numeroSecuriteSociale) {
        return patientRepository.findById(numeroSecuriteSociale)
                .orElseThrow(() -> new RessourceIntrouvableException("Patient", numeroSecuriteSociale));
    }

    private Medecin chargerMedecin(String matricule) {
        return medecinRepository.findById(matricule)
                .orElseThrow(() -> new RessourceIntrouvableException("Médecin", matricule));
    }

    private LocalDateTime maintenant() {
        return LocalDateTime.now(horloge);
    }
}
