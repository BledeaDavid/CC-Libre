package fr.cabinetmedical.api.integration;

import fr.cabinetmedical.api.entity.Consultation;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Tests de bout en bout des cas d'usage du cabinet : planning, prescription, documents joints et recherches.
 */
class ParcoursConsultationIntegrationTest extends IntegrationTestSupport {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void programmerPrescrireJoindreUnDocumentPuisAnnulerUneConsultation() throws Exception {
        String medecin = jeton("medecin", "medecin-test");
        LocalDateTime date = dansJours(7, 10);

        // 1. Programmation d'une consultation à venir
        MvcResult creation = mockMvc.perform(post("/api/consultations").header(HttpHeaders.AUTHORIZATION, medecin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requeteConsultation(date, NSS_DUPONT, "MED001")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.dateConsultation").value(date.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)))
                .andExpect(jsonPath("$.patient.nom").value("Jean Dupont"))
                .andExpect(jsonPath("$.medecin.nom").value("Sophie Martin"))
                .andReturn();
        long numero = lireNumero(creation, "$.numero");
        assertThat(creation.getResponse().getHeader(HttpHeaders.LOCATION)).endsWith("/api/consultations/" + numero);

        // 2. Prescription : création (une seule fois), puis modification (ajout, mise à jour et retrait)
        String prescription = """
                {"medicaments":[{"codeMedicament":"PARA1000","nombrePrises":3},
                                {"codeMedicament":"IBU400","nombrePrises":2}]}""";
        mockMvc.perform(put("/api/consultations/{numero}/prescriptions", numero)
                        .header(HttpHeaders.AUTHORIZATION, medecin)
                        .contentType(MediaType.APPLICATION_JSON).content(prescription))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Cette consultation n'a pas encore de prescription : créez-la"));
        MvcResult prescrite = mockMvc.perform(post("/api/consultations/{numero}/prescriptions", numero)
                        .header(HttpHeaders.AUTHORIZATION, medecin)
                        .contentType(MediaType.APPLICATION_JSON).content(prescription))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$[*].codeMedicament", contains("IBU400", "PARA1000")))
                .andReturn();
        assertThat(prescrite.getResponse().getHeader(HttpHeaders.LOCATION))
                .endsWith("/api/consultations/" + numero + "/prescriptions");
        mockMvc.perform(post("/api/consultations/{numero}/prescriptions", numero)
                        .header(HttpHeaders.AUTHORIZATION, medecin)
                        .contentType(MediaType.APPLICATION_JSON).content(prescription))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Cette consultation a déjà une prescription : modifiez-la"));
        mockMvc.perform(put("/api/consultations/{numero}/prescriptions", numero)
                        .header(HttpHeaders.AUTHORIZATION, medecin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"medicaments":[{"codeMedicament":"PARA1000","nombrePrises":4},
                                                {"codeMedicament":"AMOX500","nombrePrises":1}]}"""))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/consultations/{numero}/prescriptions", numero)
                        .header(HttpHeaders.AUTHORIZATION, medecin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].codeMedicament").value("AMOX500"))
                .andExpect(jsonPath("$[0].libelleMedicament").value("Amoxicilline 500 mg"))
                .andExpect(jsonPath("$[0].nombrePrises").value(1))
                .andExpect(jsonPath("$[1].codeMedicament").value("PARA1000"))
                .andExpect(jsonPath("$[1].nombrePrises").value(4));

        // 3. Document joint, listé puis téléchargé
        byte[] contenu = "Compte rendu de consultation".getBytes(StandardCharsets.UTF_8);
        MvcResult ajout = mockMvc.perform(multipart("/api/consultations/{numero}/documents", numero)
                        .file(new MockMultipartFile("fichier", "compte-rendu.txt", "text/plain", contenu))
                        .header(HttpHeaders.AUTHORIZATION, medecin))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.taille").value(contenu.length))
                .andReturn();
        long idDocument = lireNumero(ajout, "$.id");
        // Le contenu est enregistré en base, dans sa propre table
        assertThat(jdbcTemplate.queryForObject("select donnees from contenu_document", byte[].class))
                .isEqualTo(contenu);

        mockMvc.perform(get("/api/consultations/{numero}/documents", numero).header(HttpHeaders.AUTHORIZATION, medecin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nomFichier").value("compte-rendu.txt"));
        mockMvc.perform(get("/api/consultations/{numero}/documents/{id}", numero, idDocument)
                        .header(HttpHeaders.AUTHORIZATION, medecin))
                .andExpect(status().isOk())
                .andExpect(content().bytes(contenu));

        // 4. La consultation figure dans l'historique du patient
        mockMvc.perform(get("/api/patients/{nss}/consultations", NSS_DUPONT).header(HttpHeaders.AUTHORIZATION, medecin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].numero").value(numero));

        // 5. Annulation : consultation, prescription et document supprimés, fichier compris
        mockMvc.perform(delete("/api/consultations/{numero}", numero).header(HttpHeaders.AUTHORIZATION, medecin))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/consultations/{numero}", numero).header(HttpHeaders.AUTHORIZATION, medecin))
                .andExpect(status().isNotFound());
        assertThat(documentRepository.count()).isZero();
        assertThat(jdbcTemplate.queryForObject("select count(*) from contenu_document", Long.class)).isZero();
    }

    @Test
    void unMedecinNePeutPasAvoirDeuxConsultationsAuMemeCreneau() throws Exception {
        String secretaire = jeton("secretaire", "secretaire-test");
        LocalDateTime creneau = dansJours(5, 14);

        mockMvc.perform(post("/api/consultations").header(HttpHeaders.AUTHORIZATION, secretaire)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requeteConsultation(creneau, NSS_DUPONT, "MED001")))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/consultations").header(HttpHeaders.AUTHORIZATION, secretaire)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requeteConsultation(creneau, NSS_DURAND, "MED001")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(containsString("MED001 a déjà une consultation")));
        mockMvc.perform(post("/api/consultations").header(HttpHeaders.AUTHORIZATION, secretaire)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requeteConsultation(creneau, NSS_DURAND, "MED002")))
                .andExpect(status().isCreated());
    }

    @Test
    void uneConsultationPasseeNePeutNiEtreModifieeNiSupprimee() throws Exception {
        Consultation passee = consultationRepository.save(Consultation.historique(
                LocalDateTime.now().minusDays(10).truncatedTo(ChronoUnit.MINUTES),
                patientRepository.findById(NSS_DUPONT).orElseThrow(),
                medecinRepository.findById("MED001").orElseThrow()));
        String secretaire = jeton("secretaire", "secretaire-test");

        mockMvc.perform(put("/api/consultations/{numero}", passee.getNumero())
                        .header(HttpHeaders.AUTHORIZATION, secretaire)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requeteConsultation(dansJours(3, 9), NSS_DUPONT, "MED001")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(containsString("a déjà eu lieu")));
        mockMvc.perform(delete("/api/consultations/{numero}", passee.getNumero())
                        .header(HttpHeaders.AUTHORIZATION, secretaire))
                .andExpect(status().isConflict());
        assertThat(consultationRepository.existsById(passee.getNumero())).isTrue();
    }

    @Test
    void programmerDansLePasseOuAvecDesReferencesInconnuesEstRefuse() throws Exception {
        String secretaire = jeton("secretaire", "secretaire-test");

        mockMvc.perform(post("/api/consultations").header(HttpHeaders.AUTHORIZATION, secretaire)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requeteConsultation(LocalDateTime.now().minusDays(1), NSS_DUPONT, "MED001")))
                .andExpect(status().isUnprocessableEntity());
        mockMvc.perform(post("/api/consultations").header(HttpHeaders.AUTHORIZATION, secretaire)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requeteConsultation(dansJours(2, 9), "999999999999999", "MED001")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Patient introuvable : 999999999999999"));
        mockMvc.perform(post("/api/consultations").header(HttpHeaders.AUTHORIZATION, secretaire)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requeteConsultation(dansJours(2, 9), NSS_DUPONT, "MED999")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Médecin introuvable : MED999"));
    }

    @Test
    void unMedicamentInconnuEstSignaleLorsDeLaPrescription() throws Exception {
        String medecin = jeton("medecin", "medecin-test");
        Consultation consultation = consultationRepository.save(Consultation.historique(
                LocalDateTime.now().minusDays(1).truncatedTo(ChronoUnit.MINUTES),
                patientRepository.findById(NSS_DUPONT).orElseThrow(),
                medecinRepository.findById("MED001").orElseThrow()));

        mockMvc.perform(post("/api/consultations/{numero}/prescriptions", consultation.getNumero())
                        .header(HttpHeaders.AUTHORIZATION, medecin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"medicaments\":[{\"codeMedicament\":\"INCONNU\",\"nombrePrises\":1}]}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Médicament(s) introuvable(s) : INCONNU"));
    }

    @Test
    void rechercherDesPatientsDesMedecinsEtDesMedicaments() throws Exception {
        String secretaire = jeton("secretaire", "secretaire-test");

        mockMvc.perform(get("/api/patients").param("recherche", "dupont").header(HttpHeaders.AUTHORIZATION, secretaire))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].nom").value("Jean Dupont"));
        mockMvc.perform(get("/api/patients/{nss}", NSS_DUPONT).header(HttpHeaders.AUTHORIZATION, secretaire))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nom").value("Jean Dupont"));
        mockMvc.perform(get("/api/medecins/{matricule}", "MED001").header(HttpHeaders.AUTHORIZATION, secretaire))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nom").value("Sophie Martin"));
        mockMvc.perform(get("/api/patients").param("recherche", "2 79 03").header(HttpHeaders.AUTHORIZATION, secretaire))
                .andExpect(jsonPath("$.content[0].nom").value("Marie Durand"));
        mockMvc.perform(get("/api/patients").param("size", "1").param("sort", "nom,desc")
                        .header(HttpHeaders.AUTHORIZATION, secretaire))
                .andExpect(jsonPath("$.content[0].nom").value("Marie Durand"))
                .andExpect(jsonPath("$.totalPages").value(2));
        mockMvc.perform(get("/api/medecins").param("recherche", "med002").header(HttpHeaders.AUTHORIZATION, secretaire))
                .andExpect(jsonPath("$.content[0].nom").value("Karim Benali"));
        mockMvc.perform(get("/api/medicaments").param("recherche", "ibu").header(HttpHeaders.AUTHORIZATION, secretaire))
                .andExpect(jsonPath("$.content[0].code").value("IBU400"));
        mockMvc.perform(get("/api/patients").param("sort", "inconnu").header(HttpHeaders.AUTHORIZATION, secretaire))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Critère de tri inconnu : inconnu"));
        mockMvc.perform(get("/api/patients/{nss}/consultations", "000000000000000")
                        .header(HttpHeaders.AUTHORIZATION, secretaire))
                .andExpect(status().isNotFound());
    }
}
