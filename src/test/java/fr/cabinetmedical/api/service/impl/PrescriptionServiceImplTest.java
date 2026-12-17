package fr.cabinetmedical.api.service.impl;

import fr.cabinetmedical.api.dto.LignePrescriptionRequest;
import fr.cabinetmedical.api.dto.PrescriptionDto;
import fr.cabinetmedical.api.dto.PrescriptionRequest;
import fr.cabinetmedical.api.entity.Consultation;
import fr.cabinetmedical.api.entity.Medecin;
import fr.cabinetmedical.api.entity.Medicament;
import fr.cabinetmedical.api.entity.Patient;
import fr.cabinetmedical.api.entity.Prescription;
import fr.cabinetmedical.api.exception.ConflitException;
import fr.cabinetmedical.api.exception.RessourceIntrouvableException;
import fr.cabinetmedical.api.mapper.PrescriptionMapper;
import fr.cabinetmedical.api.repository.ConsultationRepository;
import fr.cabinetmedical.api.repository.MedicamentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

/**
 * Tests unitaires de {@link PrescriptionServiceImpl}.
 */
@ExtendWith(MockitoExtension.class)
class PrescriptionServiceImplTest {

    @Mock
    private ConsultationRepository consultationRepository;
    @Mock
    private MedicamentRepository medicamentRepository;

    private final Medicament paracetamol = new Medicament("PARA1000", "Paracétamol 1000 mg");
    private final Medicament ibuprofene = new Medicament("IBU400", "Ibuprofène 400 mg");

    private PrescriptionServiceImpl service;
    private Consultation consultation;

    @BeforeEach
    void preparer() {
        service = new PrescriptionServiceImpl(consultationRepository, medicamentRepository, new PrescriptionMapper());
        consultation = Consultation.historique(LocalDateTime.of(2026, 5, 2, 9, 0),
                new Patient("185057512345623", "Jean Dupont"), new Medecin("MED001", "Sophie Martin"));
        ReflectionTestUtils.setField(consultation, "numero", 7L);
        consultation.prescrire(paracetamol, 3);
    }

    @Test
    void listerRetourneLesMedicamentsPrescritsTriesParCode() {
        consultation.prescrire(ibuprofene, 2);
        when(consultationRepository.findWithPrescriptionsByNumero(7L)).thenReturn(Optional.of(consultation));

        assertThat(service.lister(7L)).containsExactly(
                new PrescriptionDto("IBU400", "Ibuprofène 400 mg", 2),
                new PrescriptionDto("PARA1000", "Paracétamol 1000 mg", 3));
    }

    @Test
    void creerPrescritLesMedicamentsDUneConsultationSansPrescription() {
        Consultation sansPrescription = Consultation.historique(LocalDateTime.of(2026, 5, 3, 9, 0),
                new Patient("279036912345687", "Marie Durand"), new Medecin("MED002", "Karim Benali"));
        when(consultationRepository.findWithPrescriptionsByNumero(8L)).thenReturn(Optional.of(sansPrescription));
        when(medicamentRepository.findAllById(Set.of("PARA1000", "IBU400"))).thenReturn(List.of(paracetamol, ibuprofene));

        List<PrescriptionDto> resultat = service.creer(8L, new PrescriptionRequest(List.of(
                new LignePrescriptionRequest("PARA1000", 3),
                new LignePrescriptionRequest("IBU400", 2))));

        assertThat(resultat).containsExactly(
                new PrescriptionDto("IBU400", "Ibuprofène 400 mg", 2),
                new PrescriptionDto("PARA1000", "Paracétamol 1000 mg", 3));
    }

    @Test
    void creerUneDeuxiemePrescriptionEstRefuseSansModifierLaPremiere() {
        when(consultationRepository.findWithPrescriptionsByNumero(7L)).thenReturn(Optional.of(consultation));
        when(medicamentRepository.findAllById(Set.of("IBU400"))).thenReturn(List.of(ibuprofene));
        PrescriptionRequest requete = new PrescriptionRequest(List.of(new LignePrescriptionRequest("IBU400", 1)));

        assertThatThrownBy(() -> service.creer(7L, requete))
                .isInstanceOf(ConflitException.class)
                .hasMessage("Cette consultation a déjà une prescription : modifiez-la");
        assertThat(consultation.getPrescriptions())
                .extracting(Prescription::getCodeMedicament)
                .containsExactly("PARA1000");
    }

    @Test
    void modifierAppliqueLaNouvelleListeDeMedicaments() {
        when(consultationRepository.findWithPrescriptionsByNumero(7L)).thenReturn(Optional.of(consultation));
        when(medicamentRepository.findAllById(Set.of("IBU400"))).thenReturn(List.of(ibuprofene));

        List<PrescriptionDto> resultat = service.modifier(7L,
                new PrescriptionRequest(List.of(new LignePrescriptionRequest("IBU400", 2))));

        assertThat(resultat).containsExactly(new PrescriptionDto("IBU400", "Ibuprofène 400 mg", 2));
        assertThat(consultation.getPrescriptions())
                .extracting(Prescription::getCodeMedicament)
                .containsExactly("IBU400");
    }

    @Test
    void unMedicamentInconnuEstSignaleSansModifierLaPrescription() {
        when(consultationRepository.findWithPrescriptionsByNumero(7L)).thenReturn(Optional.of(consultation));
        when(medicamentRepository.findAllById(Set.of("IBU400", "INCONNU"))).thenReturn(List.of(ibuprofene));
        PrescriptionRequest requete = new PrescriptionRequest(List.of(
                new LignePrescriptionRequest("IBU400", 1),
                new LignePrescriptionRequest("INCONNU", 1)));

        assertThatThrownBy(() -> service.modifier(7L, requete))
                .isInstanceOf(RessourceIntrouvableException.class)
                .hasMessage("Médicament(s) introuvable(s) : INCONNU");
        assertThat(consultation.getPrescriptions())
                .extracting(Prescription::getCodeMedicament)
                .containsExactly("PARA1000");
    }

    @Test
    void uneConsultationInconnueEstSignalee() {
        when(consultationRepository.findWithPrescriptionsByNumero(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.lister(99L))
                .isInstanceOf(RessourceIntrouvableException.class)
                .hasMessage("Consultation introuvable : 99");
    }
}
