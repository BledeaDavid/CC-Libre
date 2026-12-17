package fr.cabinetmedical.api.service.impl;

import fr.cabinetmedical.api.dto.PageResponse;
import fr.cabinetmedical.api.dto.PatientDto;
import fr.cabinetmedical.api.entity.Patient;
import fr.cabinetmedical.api.exception.RessourceIntrouvableException;
import fr.cabinetmedical.api.mapper.PatientMapper;
import fr.cabinetmedical.api.repository.PatientRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Tests unitaires de {@link PatientServiceImpl} et de la recherche générique {@link RechercheParMotCle}.
 */
@ExtendWith(MockitoExtension.class)
class PatientServiceImplTest {

    private static final Patient DUPONT = new Patient("185057512345623", "Jean Dupont");
    private static final Patient DURAND = new Patient("279036912345687", "Marie Durand");

    @Mock
    private PatientRepository patientRepository;

    private PatientServiceImpl service;

    @BeforeEach
    void creerService() {
        service = new PatientServiceImpl(patientRepository, new PatientMapper());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = "   ")
    void sansTermeDeRechercheTousLesPatientsSontPagines(String recherche) {
        Pageable pageable = PageRequest.of(0, 2, Sort.by("nom"));
        when(patientRepository.findAll(pageable)).thenReturn(new PageImpl<>(List.of(DUPONT, DURAND), pageable, 3));

        PageResponse<PatientDto> page = service.rechercher(recherche, pageable);

        assertThat(page.content()).extracting(PatientDto::nom).containsExactly("Jean Dupont", "Marie Durand");
        assertThat(page.page()).isZero();
        assertThat(page.size()).isEqualTo(2);
        assertThat(page.totalElements()).isEqualTo(3);
        assertThat(page.totalPages()).isEqualTo(2);
        assertThat(page.first()).isTrue();
        assertThat(page.last()).isFalse();
        verify(patientRepository, never()).rechercher(any(), any());
    }

    @Test
    void leTermeDeRechercheEstNettoyeAvantLaRequete() {
        Pageable pageable = PageRequest.of(0, 20);
        when(patientRepository.rechercher("dupont", pageable)).thenReturn(new PageImpl<>(List.of(DUPONT), pageable, 1));

        assertThat(service.rechercher("  dupont ", pageable).content())
                .containsExactly(new PatientDto("185057512345623", "Jean Dupont"));
    }

    @Test
    void trouverUnPatientConnu() {
        when(patientRepository.findById("185057512345623")).thenReturn(Optional.of(DUPONT));

        assertThat(service.trouver("185057512345623")).isEqualTo(new PatientDto("185057512345623", "Jean Dupont"));
    }

    @Test
    void trouverUnPatientInconnuEstRefuse() {
        when(patientRepository.findById("000")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.trouver("000"))
                .isInstanceOf(RessourceIntrouvableException.class)
                .hasMessage("Patient introuvable : 000");
    }
}
