package fr.cabinetmedical.api.controller;

import fr.cabinetmedical.api.dto.LoginRequest;
import fr.cabinetmedical.api.dto.PageResponse;
import fr.cabinetmedical.api.entity.Role;
import fr.cabinetmedical.api.filter.JournalisationRequetesFilter;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.Test;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpHeaders;

import java.util.List;
import java.util.Set;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.startsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Tests des erreurs techniques produites par Spring MVC (traduites en français) et de l'identifiant de
 * corrélation des requêtes.
 */
class ErreursTechniquesTest extends ControleurTestSupport {

    @Test
    void uneMethodeNonSupporteeRetourne405EnFrancais() throws Exception {
        mockMvc.perform(patch("/api/patients").with(connecte(Role.SECRETAIRE)))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(header().string(HttpHeaders.ALLOW, containsString("GET")))
                .andExpect(jsonPath("$.title").value("Méthode non autorisée"))
                .andExpect(jsonPath("$.detail").value(startsWith("La méthode PATCH est refusée pour cette ressource")))
                .andExpect(jsonPath("$.horodatage").exists());
    }

    @Test
    void uneAdresseInconnueRetourne404EnFrancais() throws Exception {
        mockMvc.perform(get("/api/inconnue").with(connecte(Role.SECRETAIRE)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Ressource introuvable"))
                .andExpect(jsonPath("$.detail").value("Aucune ressource ne correspond à cette adresse."))
                .andExpect(jsonPath("$.horodatage").exists());
    }

    @Test
    void uneModificationConcurrenteRetourne409() throws Exception {
        when(patientService.trouver("1")).thenThrow(new OptimisticLockingFailureException("version obsolète"));

        mockMvc.perform(get("/api/patients/1").with(connecte(Role.SECRETAIRE)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Conflit"))
                .andExpect(jsonPath("$.detail").value(startsWith("L'opération est en conflit")));
    }

    @Test
    void uneErreurInattendueRetourne500SansDivulguerSaCause() throws Exception {
        when(patientService.trouver("1")).thenThrow(new IllegalStateException("détail interne confidentiel"));

        mockMvc.perform(get("/api/patients/1").with(connecte(Role.SECRETAIRE)))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.title").value("Erreur interne"))
                .andExpect(jsonPath("$.detail").value("Une erreur inattendue est survenue."))
                .andExpect(content().string(not(containsString("confidentiel"))));
    }

    @Test
    void uneContrainteVioleeDansLaCoucheServiceRetourne400AvecLeDetailParChamp() throws Exception {
        Set<ConstraintViolation<LoginRequest>> violations;
        try (ValidatorFactory fabrique = Validation.buildDefaultValidatorFactory()) {
            violations = fabrique.getValidator().validate(new LoginRequest("medecin", ""));
        }
        when(patientService.trouver("1")).thenThrow(new ConstraintViolationException(violations));

        mockMvc.perform(get("/api/patients/1").with(connecte(Role.SECRETAIRE)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs.motDePasse").value("Le mot de passe est obligatoire"));
    }

    @Test
    void lIdentifiantDeCorrelationRecuEstRenvoye() throws Exception {
        when(medicamentService.rechercher(isNull(), any(Pageable.class)))
                .thenReturn(new PageResponse<>(List.of(), 0, 20, 0, 0, true, true));

        mockMvc.perform(get("/api/medicaments").with(connecte(Role.MEDECIN))
                        .header(JournalisationRequetesFilter.EN_TETE_ID_REQUETE, "demo-42"))
                .andExpect(status().isOk())
                .andExpect(header().string(JournalisationRequetesFilter.EN_TETE_ID_REQUETE, "demo-42"));
    }

    @Test
    void unIdentifiantDeCorrelationInvalideEstRemplaceParUnUuid() throws Exception {
        mockMvc.perform(get("/api/inconnue").with(connecte(Role.MEDECIN))
                        .header(JournalisationRequetesFilter.EN_TETE_ID_REQUETE, "injection\r\nde log"))
                .andExpect(header().string(JournalisationRequetesFilter.EN_TETE_ID_REQUETE,
                        matchesPattern("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}")));
    }
}
