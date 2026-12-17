package fr.cabinetmedical.api.controller;

import fr.cabinetmedical.api.dto.ConsultationDto;
import fr.cabinetmedical.api.dto.ConsultationRequest;
import fr.cabinetmedical.api.dto.MedecinDto;
import fr.cabinetmedical.api.dto.PatientDto;
import fr.cabinetmedical.api.entity.Role;
import fr.cabinetmedical.api.exception.ConflitException;
import fr.cabinetmedical.api.exception.RegleMetierException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

import java.time.LocalDateTime;

import static org.hamcrest.Matchers.startsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Tests web du planning des consultations : codes HTTP, validation et traduction des erreurs métier.
 */
class ConsultationControllerTest extends ControleurTestSupport {

    private static final String REQUETE_VALIDE = """
            {"dateConsultation":"2027-01-15T10:30:00",
             "numeroSecuriteSociale":"185057512345623",
             "matriculeMedecin":"MED001"}""";

    private static final ConsultationDto CONSULTATION = new ConsultationDto(42L,
            LocalDateTime.of(2027, 1, 15, 10, 30),
            new PatientDto("185057512345623", "Jean Dupont"),
            new MedecinDto("MED001", "Sophie Martin"));

    @Test
    void programmerRetourne201EtLEmplacementDeLaNouvelleConsultation() throws Exception {
        when(consultationService.programmer(any())).thenReturn(CONSULTATION);

        mockMvc.perform(post("/api/consultations").with(connecte(Role.SECRETAIRE))
                        .contentType(MediaType.APPLICATION_JSON).content(REQUETE_VALIDE))
                .andExpect(status().isCreated())
                .andExpect(header().string(HttpHeaders.LOCATION, "http://localhost/api/consultations/42"))
                .andExpect(jsonPath("$.numero").value(42))
                .andExpect(jsonPath("$.dateConsultation").value("2027-01-15T10:30:00"))
                .andExpect(jsonPath("$.patient.nom").value("Jean Dupont"))
                .andExpect(jsonPath("$.medecin.matricule").value("MED001"));

        verify(consultationService).programmer(new ConsultationRequest(
                LocalDateTime.of(2027, 1, 15, 10, 30), "185057512345623", "MED001"));
    }

    @Test
    void uneRequeteIncompleteRetourne400AvecLeDetailParChamp() throws Exception {
        mockMvc.perform(post("/api/consultations").with(connecte(Role.SECRETAIRE))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"matriculeMedecin\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Requête invalide"))
                .andExpect(jsonPath("$.erreurs.dateConsultation").value("La date de consultation est obligatoire"))
                .andExpect(jsonPath("$.erreurs.numeroSecuriteSociale")
                        .value("Le numéro de sécurité sociale du patient est obligatoire"))
                .andExpect(jsonPath("$.erreurs.matriculeMedecin").value("Le matricule du médecin est obligatoire"));
        verifyNoInteractions(consultationService);
    }

    @Test
    void unCorpsIllisibleRetourne400EnFrancais() throws Exception {
        mockMvc.perform(post("/api/consultations").with(connecte(Role.SECRETAIRE))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"dateConsultation\":\"15/01/2027\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Requête illisible"))
                .andExpect(jsonPath("$.detail").value(startsWith("Le corps de la requête est absent")))
                .andExpect(jsonPath("$.horodatage").exists());
        verifyNoInteractions(consultationService);
    }

    @Test
    void unNumeroNonNumeriqueRetourne400EnFrancais() throws Exception {
        mockMvc.perform(get("/api/consultations/abc").with(connecte(Role.SECRETAIRE)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Requête invalide"))
                .andExpect(jsonPath("$.detail").value("La valeur « abc » n'est pas valide pour le paramètre « numero »."));
    }

    @Test
    void unCreneauDejaPrisRetourne409() throws Exception {
        when(consultationService.programmer(any())).thenThrow(
                new ConflitException("Le médecin MED001 a déjà une consultation le 15/01/2027 à 10:30"));

        mockMvc.perform(post("/api/consultations").with(connecte(Role.SECRETAIRE))
                        .contentType(MediaType.APPLICATION_JSON).content(REQUETE_VALIDE))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Conflit"))
                .andExpect(jsonPath("$.detail").value("Le médecin MED001 a déjà une consultation le 15/01/2027 à 10:30"));
    }

    @Test
    void uneDatePasseeRetourne422() throws Exception {
        when(consultationService.programmer(any())).thenThrow(new RegleMetierException(
                "La date de consultation doit être postérieure à la date et à l'heure actuelles"));

        mockMvc.perform(post("/api/consultations").with(connecte(Role.SECRETAIRE))
                        .contentType(MediaType.APPLICATION_JSON).content(REQUETE_VALIDE))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.title").value("Règle métier non respectée"));
    }

    @Test
    void modifierRetourneLaConsultationMiseAJour() throws Exception {
        when(consultationService.modifier(eq(42L), any())).thenReturn(CONSULTATION);

        mockMvc.perform(put("/api/consultations/42").with(connecte(Role.SECRETAIRE))
                        .contentType(MediaType.APPLICATION_JSON).content(REQUETE_VALIDE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.numero").value(42));
    }

    @Test
    void supprimerRetourne204() throws Exception {
        mockMvc.perform(delete("/api/consultations/42").with(connecte(Role.SECRETAIRE)))
                .andExpect(status().isNoContent());

        verify(consultationService).supprimer(42L);
    }

    @Test
    void sansJetonLAccesEstRefuseAvec401() throws Exception {
        mockMvc.perform(get("/api/consultations/42"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, startsWith("Bearer")))
                .andExpect(jsonPath("$.title").value("Authentification requise"))
                .andExpect(jsonPath("$.instance").value("/api/consultations/42"));
        verifyNoInteractions(consultationService);
    }
}
