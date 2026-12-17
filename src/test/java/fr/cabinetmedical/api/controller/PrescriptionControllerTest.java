package fr.cabinetmedical.api.controller;

import fr.cabinetmedical.api.dto.LignePrescriptionRequest;
import fr.cabinetmedical.api.dto.PrescriptionDto;
import fr.cabinetmedical.api.dto.PrescriptionRequest;
import fr.cabinetmedical.api.entity.Role;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Tests web des prescriptions : droits d'accès par rôle (hiérarchie des rôles) et validation.
 */
class PrescriptionControllerTest extends ControleurTestSupport {

    private static final List<PrescriptionDto> PRESCRIPTION = List.of(
            new PrescriptionDto("PARA1000", "Paracétamol 1000 mg", 3));

    @Test
    void unMedecinConsulteLesMedicamentsPrescrits() throws Exception {
        when(prescriptionService.lister(42L)).thenReturn(PRESCRIPTION);

        mockMvc.perform(get("/api/consultations/42/prescriptions").with(connecte(Role.MEDECIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].codeMedicament").value("PARA1000"))
                .andExpect(jsonPath("$[0].libelleMedicament").value("Paracétamol 1000 mg"))
                .andExpect(jsonPath("$[0].nombrePrises").value(3));
    }

    @Test
    void unAdministrateurHeriteDesDroitsDuMedecin() throws Exception {
        when(prescriptionService.lister(42L)).thenReturn(PRESCRIPTION);

        mockMvc.perform(get("/api/consultations/42/prescriptions").with(connecte(Role.ADMIN)))
                .andExpect(status().isOk());
    }

    @Test
    void uneSecretaireNAPasAccesALaPrescription() throws Exception {
        mockMvc.perform(get("/api/consultations/42/prescriptions").with(connecte(Role.SECRETAIRE)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.title").value("Accès refusé"));
        verifyNoInteractions(prescriptionService);
    }

    @Test
    void unMedecinCreeLaPrescription() throws Exception {
        when(prescriptionService.creer(eq(42L), any())).thenReturn(PRESCRIPTION);

        mockMvc.perform(post("/api/consultations/42/prescriptions").with(connecte(Role.MEDECIN))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"medicaments\":[{\"codeMedicament\":\"PARA1000\",\"nombrePrises\":3}]}"))
                .andExpect(status().isCreated())
                .andExpect(header().string(HttpHeaders.LOCATION, "http://localhost/api/consultations/42/prescriptions"))
                .andExpect(jsonPath("$[0].codeMedicament").value("PARA1000"));

        verify(prescriptionService).creer(42L,
                new PrescriptionRequest(List.of(new LignePrescriptionRequest("PARA1000", 3))));
    }

    @Test
    void uneSecretaireNePeutPasCreerDePrescription() throws Exception {
        mockMvc.perform(post("/api/consultations/42/prescriptions").with(connecte(Role.SECRETAIRE))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"medicaments\":[{\"codeMedicament\":\"PARA1000\",\"nombrePrises\":3}]}"))
                .andExpect(status().isForbidden());
        verifyNoInteractions(prescriptionService);
    }

    @Test
    void unMedecinModifieLaPrescription() throws Exception {
        when(prescriptionService.modifier(eq(42L), any())).thenReturn(PRESCRIPTION);

        mockMvc.perform(put("/api/consultations/42/prescriptions").with(connecte(Role.MEDECIN))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"medicaments\":[{\"codeMedicament\":\"PARA1000\",\"nombrePrises\":3}]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nombrePrises").value(3));

        verify(prescriptionService).modifier(42L,
                new PrescriptionRequest(List.of(new LignePrescriptionRequest("PARA1000", 3))));
    }

    @Test
    void uneLigneInvalideEstRefuseeAvecLeDetailDuChamp() throws Exception {
        mockMvc.perform(put("/api/consultations/42/prescriptions").with(connecte(Role.MEDECIN))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"medicaments\":[{\"codeMedicament\":\"PARA1000\",\"nombrePrises\":0}]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs['medicaments[0].nombrePrises']")
                        .value("Le nombre de prises doit être strictement positif"));
        verifyNoInteractions(prescriptionService);
    }

    @Test
    void uneListeAbsenteEstRefusee() throws Exception {
        mockMvc.perform(put("/api/consultations/42/prescriptions").with(connecte(Role.MEDECIN))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs.medicaments").exists());
        verifyNoInteractions(prescriptionService);
    }
}
