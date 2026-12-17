package fr.cabinetmedical.api.service.impl;

import fr.cabinetmedical.api.dto.ConsultationDto;
import fr.cabinetmedical.api.dto.ConsultationRequest;
import fr.cabinetmedical.api.dto.PageResponse;
import fr.cabinetmedical.api.entity.Consultation;
import fr.cabinetmedical.api.entity.DocumentConsultation;
import fr.cabinetmedical.api.entity.Medecin;
import fr.cabinetmedical.api.entity.Patient;
import fr.cabinetmedical.api.exception.ConflitException;
import fr.cabinetmedical.api.exception.RegleMetierException;
import fr.cabinetmedical.api.exception.RessourceIntrouvableException;
import fr.cabinetmedical.api.mapper.ConsultationMapper;
import fr.cabinetmedical.api.mapper.MedecinMapper;
import fr.cabinetmedical.api.mapper.PatientMapper;
import fr.cabinetmedical.api.repository.ConsultationRepository;
import fr.cabinetmedical.api.repository.DocumentConsultationRepository;
import fr.cabinetmedical.api.repository.MedecinRepository;
import fr.cabinetmedical.api.repository.PatientRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Tests unitaires de {@link ConsultationServiceImpl} : dépôts simulés (Mockito), horloge figée.
 */
@ExtendWith(MockitoExtension.class)
class ConsultationServiceImplTest {

    private static final LocalDateTime MAINTENANT = LocalDateTime.of(2026, 6, 1, 8, 0);
    private static final LocalDateTime CRENEAU = LocalDateTime.of(2026, 6, 15, 10, 30);
    private static final String NSS_DUPONT = "185057512345623";
    private static final String NSS_DURAND = "279036912345687";

    @Mock
    private ConsultationRepository consultationRepository;
    @Mock
    private PatientRepository patientRepository;
    @Mock
    private MedecinRepository medecinRepository;
    @Mock
    private DocumentConsultationRepository documentRepository;

    private final Patient dupont = new Patient(NSS_DUPONT, "Jean Dupont");
    private final Medecin martin = new Medecin("MED001", "Sophie Martin");

    private ConsultationServiceImpl service;

    @BeforeEach
    void creerService() {
        Clock horloge = Clock.fixed(MAINTENANT.toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
        service = new ConsultationServiceImpl(consultationRepository, patientRepository, medecinRepository,
                documentRepository, new ConsultationMapper(new PatientMapper(), new MedecinMapper()), horloge);
    }

    @Test
    void programmerEnregistreLaConsultationQuandLeCreneauEstLibre() {
        when(patientRepository.findById(NSS_DUPONT)).thenReturn(Optional.of(dupont));
        when(medecinRepository.findById("MED001")).thenReturn(Optional.of(martin));
        when(consultationRepository.existsByMedecinMatriculeAndDateConsultation("MED001", CRENEAU)).thenReturn(false);
        when(consultationRepository.save(any(Consultation.class))).thenAnswer(appel -> appel.getArgument(0));

        ConsultationDto resultat = service.programmer(
                new ConsultationRequest(CRENEAU.plusSeconds(20), NSS_DUPONT, "MED001"));

        assertThat(resultat.dateConsultation()).isEqualTo(CRENEAU);
        assertThat(resultat.patient().nom()).isEqualTo("Jean Dupont");
        assertThat(resultat.medecin().matricule()).isEqualTo("MED001");
        verify(consultationRepository).save(any(Consultation.class));
    }

    @Test
    void programmerSurUnCreneauDejaPrisEstRefuse() {
        when(patientRepository.findById(NSS_DUPONT)).thenReturn(Optional.of(dupont));
        when(medecinRepository.findById("MED001")).thenReturn(Optional.of(martin));
        when(consultationRepository.existsByMedecinMatriculeAndDateConsultation("MED001", CRENEAU)).thenReturn(true);
        ConsultationRequest requete = new ConsultationRequest(CRENEAU, NSS_DUPONT, "MED001");

        assertThatThrownBy(() -> service.programmer(requete))
                .isInstanceOf(ConflitException.class)
                .hasMessage("Le médecin MED001 a déjà une consultation le 15/06/2026 à 10:30");
        verify(consultationRepository, never()).save(any());
    }

    @Test
    void programmerDansLePasseEstRefuseSansConsulterLePlanning() {
        when(patientRepository.findById(NSS_DUPONT)).thenReturn(Optional.of(dupont));
        when(medecinRepository.findById("MED001")).thenReturn(Optional.of(martin));
        ConsultationRequest requete = new ConsultationRequest(MAINTENANT.minusHours(1), NSS_DUPONT, "MED001");

        assertThatThrownBy(() -> service.programmer(requete)).isInstanceOf(RegleMetierException.class);
        verifyNoInteractions(consultationRepository);
    }

    @Test
    void programmerPourUnPatientInconnuEstRefuse() {
        when(patientRepository.findById("000")).thenReturn(Optional.empty());
        ConsultationRequest requete = new ConsultationRequest(CRENEAU, "000", "MED001");

        assertThatThrownBy(() -> service.programmer(requete))
                .isInstanceOf(RessourceIntrouvableException.class)
                .hasMessage("Patient introuvable : 000");
        verifyNoInteractions(medecinRepository, consultationRepository);
    }

    @Test
    void modifierReplanifieEnExcluantLaConsultationElleMemeDuControleDeCreneau() {
        Consultation consultation = numeroter(7L, Consultation.programmer(CRENEAU, dupont, martin, MAINTENANT));
        LocalDateTime nouveauCreneau = CRENEAU.plusDays(1);
        when(consultationRepository.findWithPatientAndMedecinByNumero(7L)).thenReturn(Optional.of(consultation));
        when(patientRepository.findById(NSS_DURAND)).thenReturn(Optional.of(new Patient(NSS_DURAND, "Marie Durand")));
        when(medecinRepository.findById("MED002")).thenReturn(Optional.of(new Medecin("MED002", "Karim Benali")));
        when(consultationRepository.existsByMedecinMatriculeAndDateConsultationAndNumeroNot(
                "MED002", nouveauCreneau, 7L)).thenReturn(false);

        ConsultationDto resultat = service.modifier(7L, new ConsultationRequest(nouveauCreneau, NSS_DURAND, "MED002"));

        assertThat(resultat.numero()).isEqualTo(7L);
        assertThat(resultat.dateConsultation()).isEqualTo(nouveauCreneau);
        assertThat(resultat.patient().nom()).isEqualTo("Marie Durand");
        assertThat(resultat.medecin().nom()).isEqualTo("Karim Benali");
    }

    @Test
    void modifierUneConsultationPasseeEstRefuse() {
        Consultation passee = numeroter(3L, Consultation.historique(MAINTENANT.minusDays(2), dupont, martin));
        when(consultationRepository.findWithPatientAndMedecinByNumero(3L)).thenReturn(Optional.of(passee));
        when(patientRepository.findById(NSS_DUPONT)).thenReturn(Optional.of(dupont));
        when(medecinRepository.findById("MED001")).thenReturn(Optional.of(martin));
        ConsultationRequest requete = new ConsultationRequest(CRENEAU, NSS_DUPONT, "MED001");

        assertThatThrownBy(() -> service.modifier(3L, requete))
                .isInstanceOf(ConflitException.class)
                .hasMessage("La consultation n°3 a déjà eu lieu : elle ne peut plus être modifiée");
    }

    @Test
    void supprimerEffaceLesDocumentsPuisLaConsultation() {
        Consultation consultation = numeroter(7L, Consultation.programmer(CRENEAU, dupont, martin, MAINTENANT));
        DocumentConsultation premier = new DocumentConsultation(
                consultation, "ordonnance.pdf", "application/pdf", new byte[10], MAINTENANT);
        DocumentConsultation second = new DocumentConsultation(
                consultation, "radio.png", "image/png", new byte[20], MAINTENANT);
        when(consultationRepository.findById(7L)).thenReturn(Optional.of(consultation));
        when(documentRepository.findByConsultationNumeroOrderByDateAjoutAscIdAsc(7L))
                .thenReturn(List.of(premier, second));

        service.supprimer(7L);

        InOrder ordre = inOrder(documentRepository, consultationRepository);
        ordre.verify(documentRepository).deleteAll(List.of(premier, second));
        ordre.verify(consultationRepository).delete(consultation);
    }

    @Test
    void supprimerUneConsultationPasseeEstRefuse() {
        Consultation passee = numeroter(3L, Consultation.historique(MAINTENANT.minusDays(2), dupont, martin));
        when(consultationRepository.findById(3L)).thenReturn(Optional.of(passee));

        assertThatThrownBy(() -> service.supprimer(3L)).isInstanceOf(ConflitException.class);
        verify(consultationRepository, never()).delete(any());
        verifyNoInteractions(documentRepository);
    }

    @Test
    void listerLesConsultationsDUnPatient() {
        Pageable pageable = PageRequest.of(0, 20);
        Consultation consultation = numeroter(7L, Consultation.historique(MAINTENANT.minusDays(2), dupont, martin));
        when(patientRepository.existsById(NSS_DUPONT)).thenReturn(true);
        when(consultationRepository.findByPatientNumeroSecuriteSociale(NSS_DUPONT, pageable))
                .thenReturn(new PageImpl<>(List.of(consultation), pageable, 1));

        PageResponse<ConsultationDto> page = service.listerParPatient(NSS_DUPONT, pageable);

        assertThat(page.content()).extracting(ConsultationDto::numero).containsExactly(7L);
        assertThat(page.totalElements()).isEqualTo(1);
    }

    @Test
    void listerLesConsultationsDUnPatientInconnuEstRefuse() {
        when(patientRepository.existsById("000")).thenReturn(false);
        Pageable pageable = PageRequest.of(0, 20);

        assertThatThrownBy(() -> service.listerParPatient("000", pageable))
                .isInstanceOf(RessourceIntrouvableException.class);
        verifyNoInteractions(consultationRepository);
    }

    @Test
    void trouverUneConsultationInconnueEstRefuse() {
        when(consultationRepository.findWithPatientAndMedecinByNumero(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.trouver(99L))
                .isInstanceOf(RessourceIntrouvableException.class)
                .hasMessage("Consultation introuvable : 99");
    }

    /** Simule l'identifiant attribué par la base de données. */
    private static Consultation numeroter(long numero, Consultation consultation) {
        ReflectionTestUtils.setField(consultation, "numero", numero);
        return consultation;
    }
}
