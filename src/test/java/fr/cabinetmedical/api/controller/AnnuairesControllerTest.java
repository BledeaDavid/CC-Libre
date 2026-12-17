package fr.cabinetmedical.api.controller;

import fr.cabinetmedical.api.dto.ConsultationDto;
import fr.cabinetmedical.api.dto.MedecinDto;
import fr.cabinetmedical.api.dto.MedicamentDto;
import fr.cabinetmedical.api.dto.PageResponse;
import fr.cabinetmedical.api.dto.PatientDto;
import fr.cabinetmedical.api.entity.Role;
import fr.cabinetmedical.api.exception.RessourceIntrouvableException;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.MediaType;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Tests web des annuaires : patients, médecins et médicaments (pagination, recherche, erreurs).
 */
class AnnuairesControllerTest extends ControleurTestSupport {

    private static final PatientDto DUPONT = new PatientDto("185057512345623", "Jean Dupont");

    @Test
    void listerLesPatientsAvecRechercheEtPagination() throws Exception {
        when(patientService.rechercher(eq("dupont"), any(Pageable.class)))
                .thenReturn(new PageResponse<>(List.of(DUPONT), 1, 5, 6, 2, false, true));

        mockMvc.perform(get("/api/patients")
                        .param("recherche", "dupont").param("page", "1").param("size", "5")
                        .with(connecte(Role.SECRETAIRE)))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.content[0].numeroSecuriteSociale").value("185057512345623"))
                .andExpect(jsonPath("$.content[0].nom").value("Jean Dupont"))
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.totalElements").value(6))
                .andExpect(jsonPath("$.last").value(true));

        ArgumentCaptor<Pageable> pagination = ArgumentCaptor.forClass(Pageable.class);
        verify(patientService).rechercher(eq("dupont"), pagination.capture());
        assertThat(pagination.getValue().getPageNumber()).isEqualTo(1);
        assertThat(pagination.getValue().getPageSize()).isEqualTo(5);
        assertThat(pagination.getValue().getSort()).isEqualTo(Sort.by("nom"));
    }

    @Test
    void laTailleDePageEstPlafonnee() throws Exception {
        when(patientService.rechercher(isNull(), any(Pageable.class)))
                .thenReturn(new PageResponse<>(List.of(), 0, 100, 0, 0, true, true));

        mockMvc.perform(get("/api/patients").param("size", "5000").with(connecte(Role.SECRETAIRE)))
                .andExpect(status().isOk());

        ArgumentCaptor<Pageable> pagination = ArgumentCaptor.forClass(Pageable.class);
        verify(patientService).rechercher(isNull(), pagination.capture());
        assertThat(pagination.getValue().getPageSize()).isEqualTo(100);
    }

    @Test
    void unTermeDeRechercheTropLongEstRefuse() throws Exception {
        mockMvc.perform(get("/api/patients").param("recherche", "x".repeat(101)).with(connecte(Role.SECRETAIRE)))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Requête invalide"))
                .andExpect(jsonPath("$.erreurs.recherche")
                        .value("Le terme de recherche comporte au plus 100 caractères"));
        verifyNoInteractions(patientService);
    }

    @Test
    void unPatientInconnuRetourne404AuFormatProblemDetail() throws Exception {
        when(patientService.trouver("000")).thenThrow(new RessourceIntrouvableException("Patient", "000"));

        mockMvc.perform(get("/api/patients/000").with(connecte(Role.SECRETAIRE)))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.title").value("Ressource introuvable"))
                .andExpect(jsonPath("$.detail").value("Patient introuvable : 000"))
                .andExpect(jsonPath("$.instance").value("/api/patients/000"))
                .andExpect(jsonPath("$.horodatage").exists());
    }

    @Test
    void lesConsultationsDUnPatientSontTrieesDeLaPlusRecenteALaPlusAncienneParDefaut() throws Exception {
        ConsultationDto consultation = new ConsultationDto(12L, LocalDateTime.of(2026, 5, 4, 9, 30), DUPONT,
                new MedecinDto("MED001", "Sophie Martin"));
        when(consultationService.listerParPatient(eq("185057512345623"), any(Pageable.class)))
                .thenReturn(new PageResponse<>(List.of(consultation), 0, 20, 1, 1, true, true));

        mockMvc.perform(get("/api/patients/185057512345623/consultations").with(connecte(Role.MEDECIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].numero").value(12))
                .andExpect(jsonPath("$.content[0].dateConsultation").value("2026-05-04T09:30:00"))
                .andExpect(jsonPath("$.content[0].medecin.nom").value("Sophie Martin"));

        ArgumentCaptor<Pageable> pagination = ArgumentCaptor.forClass(Pageable.class);
        verify(consultationService).listerParPatient(eq("185057512345623"), pagination.capture());
        assertThat(pagination.getValue().getSort()).isEqualTo(Sort.by(Sort.Direction.DESC, "dateConsultation"));
    }

    @Test
    void listerLesMedecinsAvecRecherche() throws Exception {
        when(medecinService.rechercher(eq("martin"), any(Pageable.class))).thenReturn(new PageResponse<>(
                List.of(new MedecinDto("MED001", "Sophie Martin")), 0, 20, 1, 1, true, true));

        mockMvc.perform(get("/api/medecins").param("recherche", "martin").with(connecte(Role.SECRETAIRE)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].matricule").value("MED001"))
                .andExpect(jsonPath("$.content[0].nom").value("Sophie Martin"));
    }

    @Test
    void unMedecinInconnuRetourne404() throws Exception {
        when(medecinService.trouver("MED999")).thenThrow(new RessourceIntrouvableException("Médecin", "MED999"));

        mockMvc.perform(get("/api/medecins/MED999").with(connecte(Role.SECRETAIRE)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Médecin introuvable : MED999"));
    }

    @Test
    void listerLesMedicaments() throws Exception {
        when(medicamentService.rechercher(eq("para"), any(Pageable.class))).thenReturn(new PageResponse<>(
                List.of(new MedicamentDto("PARA1000", "Paracétamol 1000 mg")), 0, 20, 1, 1, true, true));

        mockMvc.perform(get("/api/medicaments").param("recherche", "para").with(connecte(Role.MEDECIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].code").value("PARA1000"));
    }
}
