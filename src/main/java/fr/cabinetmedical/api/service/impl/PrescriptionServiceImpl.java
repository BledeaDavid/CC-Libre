package fr.cabinetmedical.api.service.impl;

import fr.cabinetmedical.api.dto.LignePrescriptionRequest;
import fr.cabinetmedical.api.dto.PrescriptionDto;
import fr.cabinetmedical.api.dto.PrescriptionRequest;
import fr.cabinetmedical.api.entity.Consultation;
import fr.cabinetmedical.api.entity.LignePrescription;
import fr.cabinetmedical.api.entity.Medicament;
import fr.cabinetmedical.api.exception.RessourceIntrouvableException;
import fr.cabinetmedical.api.mapper.PrescriptionMapper;
import fr.cabinetmedical.api.repository.ConsultationRepository;
import fr.cabinetmedical.api.repository.MedicamentRepository;
import fr.cabinetmedical.api.service.PrescriptionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Implémentation de la gestion des prescriptions.
 * <p>
 * Le service résout les médicaments demandés puis confie la création ou la modification à la consultation,
 * racine de l'agrégat, qui contrôle l'existence de la prescription, l'absence de doublon et la validité des
 * nombres de prises.
 * </p>
 */
@Service
@Transactional
public class PrescriptionServiceImpl implements PrescriptionService {

    private static final Logger LOG = LoggerFactory.getLogger(PrescriptionServiceImpl.class);

    private final ConsultationRepository consultationRepository;
    private final MedicamentRepository medicamentRepository;
    private final PrescriptionMapper prescriptionMapper;

    /**
     * Crée le service.
     *
     * @param consultationRepository accès aux consultations
     * @param medicamentRepository   accès aux médicaments
     * @param prescriptionMapper     conversion en DTO
     */
    public PrescriptionServiceImpl(ConsultationRepository consultationRepository,
                                   MedicamentRepository medicamentRepository,
                                   PrescriptionMapper prescriptionMapper) {
        this.consultationRepository = consultationRepository;
        this.medicamentRepository = medicamentRepository;
        this.prescriptionMapper = prescriptionMapper;
    }

    @Override
    @Transactional(readOnly = true)
    public List<PrescriptionDto> lister(Long numeroConsultation) {
        return versDtos(chargerAvecPrescriptions(numeroConsultation));
    }

    @Override
    public List<PrescriptionDto> creer(Long numeroConsultation, PrescriptionRequest requete) {
        Consultation consultation = chargerAvecPrescriptions(numeroConsultation);
        List<LignePrescription> lignes = construireLignes(requete);
        consultation.creerPrescription(lignes);
        LOG.info("Prescription de la consultation n°{} créée : {} médicament(s)", numeroConsultation, lignes.size());
        return versDtos(consultation);
    }

    @Override
    public List<PrescriptionDto> modifier(Long numeroConsultation, PrescriptionRequest requete) {
        Consultation consultation = chargerAvecPrescriptions(numeroConsultation);
        List<LignePrescription> lignes = construireLignes(requete);
        consultation.modifierPrescription(lignes);
        LOG.info("Prescription de la consultation n°{} modifiée : {} médicament(s)",
                numeroConsultation, lignes.size());
        return versDtos(consultation);
    }

    private List<LignePrescription> construireLignes(PrescriptionRequest requete) {
        Map<String, Medicament> medicaments = chargerMedicaments(requete.medicaments());
        return requete.medicaments().stream()
                .map(ligne -> new LignePrescription(medicaments.get(ligne.codeMedicament()), ligne.nombrePrises()))
                .toList();
    }

    private Consultation chargerAvecPrescriptions(Long numeroConsultation) {
        return consultationRepository.findWithPrescriptionsByNumero(numeroConsultation)
                .orElseThrow(() -> new RessourceIntrouvableException("Consultation", numeroConsultation));
    }

    private Map<String, Medicament> chargerMedicaments(List<LignePrescriptionRequest> lignes) {
        Set<String> codes = lignes.stream()
                .map(LignePrescriptionRequest::codeMedicament)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        Map<String, Medicament> trouves = medicamentRepository.findAllById(codes).stream()
                .collect(Collectors.toMap(Medicament::getCode, Function.identity()));
        List<String> inconnus = codes.stream().filter(code -> !trouves.containsKey(code)).toList();
        if (!inconnus.isEmpty()) {
            throw new RessourceIntrouvableException("Médicament(s) introuvable(s) : " + String.join(", ", inconnus));
        }
        return trouves;
    }

    private List<PrescriptionDto> versDtos(Consultation consultation) {
        return consultation.getPrescriptions().stream()
                .map(prescriptionMapper::toDto)
                .sorted(Comparator.comparing(PrescriptionDto::codeMedicament))
                .toList();
    }
}
