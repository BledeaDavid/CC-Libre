package fr.cabinetmedical.api.integration;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Tests d'intégration de la sécurité : authentification par login / mot de passe, jetons JWT, rôles,
 * CORS et ressources publiques.
 */
class SecuriteIntegrationTest extends IntegrationTestSupport {

    @Test
    void unJetonObtenuParLoginDonneAccesALApi() throws Exception {
        String secretaire = jeton("secretaire", "secretaire-test");

        mockMvc.perform(get("/api/auth/me").header(HttpHeaders.AUTHORIZATION, secretaire))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.login").value("secretaire"))
                .andExpect(jsonPath("$.roles[0]").value("SECRETAIRE"));
        mockMvc.perform(get("/api/patients").header(HttpHeaders.AUTHORIZATION, secretaire))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2));
    }

    @Test
    void unMauvaisMotDePasseOuUnLoginInconnuSontRefusesDeLaMemeFacon() throws Exception {
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"login\":\"medecin\",\"motDePasse\":\"mauvais\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Login ou mot de passe incorrect."));
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"login\":\"inconnu\",\"motDePasse\":\"mauvais\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Login ou mot de passe incorrect."));
    }

    @Test
    void sansJetonOuAvecUnJetonInvalideLAccesEstRefuse() throws Exception {
        mockMvc.perform(get("/api/patients"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, startsWith("Bearer")))
                .andExpect(jsonPath("$.title").value("Authentification requise"));
        mockMvc.perform(get("/api/patients").header(HttpHeaders.AUTHORIZATION, "Bearer jeton.falsifie.invalide"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, containsString("invalid_token")));
    }

    @Test
    void lesDroitsDependentDuRoleEtDeLaHierarchieDesRoles() throws Exception {
        String prescriptions = "/api/consultations/999999/prescriptions";

        mockMvc.perform(get(prescriptions).header(HttpHeaders.AUTHORIZATION, jeton("secretaire", "secretaire-test")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.title").value("Accès refusé"));
        // Accès autorisé : la consultation n'existe pas, d'où 404
        mockMvc.perform(get(prescriptions).header(HttpHeaders.AUTHORIZATION, jeton("medecin", "medecin-test")))
                .andExpect(status().isNotFound());
        mockMvc.perform(get(prescriptions).header(HttpHeaders.AUTHORIZATION, jeton("admin", "admin-test")))
                .andExpect(status().isNotFound());
    }

    @Test
    void seulesLesOriginesConfigureesSontAutoriseesEnCors() throws Exception {
        mockMvc.perform(options("/api/patients")
                        .header(HttpHeaders.ORIGIN, "http://localhost:4200")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, "authorization"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:4200"));
        mockMvc.perform(options("/api/patients")
                        .header(HttpHeaders.ORIGIN, "https://site-malveillant.example")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET"))
                .andExpect(status().isForbidden());
    }

    @Test
    void laDocumentationOpenApiEtLEtatDeSanteSontPublics() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").exists())
                .andExpect(jsonPath("$.paths['/api/patients']").exists())
                .andExpect(jsonPath("$.paths['/api/consultations/{numero}/documents']").exists())
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth").exists());
        mockMvc.perform(get("/swagger-ui.html"))
                .andExpect(status().is3xxRedirection());
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }
}
