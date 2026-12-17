package fr.cabinetmedical.api.integration;

import com.jayway.jsonpath.JsonPath;
import fr.cabinetmedical.api.entity.Medecin;
import fr.cabinetmedical.api.entity.Medicament;
import fr.cabinetmedical.api.entity.Patient;
import fr.cabinetmedical.api.repository.ConsultationRepository;
import fr.cabinetmedical.api.repository.DocumentConsultationRepository;
import fr.cabinetmedical.api.repository.MedecinRepository;
import fr.cabinetmedical.api.repository.MedicamentRepository;
import fr.cabinetmedical.api.repository.PatientRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.io.UnsupportedEncodingException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Socle des tests d'intégration : application complète ({@code @SpringBootTest}) avec base H2 en mémoire
 * à la place de MariaDB, sécurité et authentification JWT réelles, sollicitée via MockMvc.
 * <p>
 * Chaque test dispose d'un jeu de données neuf ; les comptes utilisateurs sont ceux du profil {@code test}.
 * </p>
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
abstract class IntegrationTestSupport {

    protected static final String NSS_DUPONT = "185057512345623";
    protected static final String NSS_DURAND = "279036912345687";

    @Autowired
    protected MockMvc mockMvc;
    @Autowired
    protected PatientRepository patientRepository;
    @Autowired
    protected MedecinRepository medecinRepository;
    @Autowired
    protected MedicamentRepository medicamentRepository;
    @Autowired
    protected ConsultationRepository consultationRepository;
    @Autowired
    protected DocumentConsultationRepository documentRepository;

    @BeforeEach
    void creerLeJeuDeDonnees() {
        patientRepository.saveAll(List.of(
                new Patient(NSS_DUPONT, "Jean Dupont"),
                new Patient(NSS_DURAND, "Marie Durand")));
        medecinRepository.saveAll(List.of(
                new Medecin("MED001", "Sophie Martin"),
                new Medecin("MED002", "Karim Benali")));
        medicamentRepository.saveAll(List.of(
                new Medicament("PARA1000", "Paracétamol 1000 mg"),
                new Medicament("IBU400", "Ibuprofène 400 mg"),
                new Medicament("AMOX500", "Amoxicilline 500 mg")));
    }

    @AfterEach
    void viderLaBase() {
        documentRepository.deleteAll();
        consultationRepository.deleteAll();
        medicamentRepository.deleteAll();
        medecinRepository.deleteAll();
        patientRepository.deleteAll();
    }

    /**
     * Se connecte via l'API et retourne la valeur de l'en-tête {@code Authorization} à utiliser.
     */
    protected String jeton(String login, String motDePasse) throws Exception {
        MvcResult resultat = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"login\":\"%s\",\"motDePasse\":\"%s\"}".formatted(login, motDePasse)))
                .andExpect(status().isOk())
                .andReturn();
        return "Bearer " + lire(resultat, "$.accessToken");
    }

    protected static String requeteConsultation(LocalDateTime date, String numeroSecuriteSociale, String matricule) {
        return "{\"dateConsultation\":\"%s\",\"numeroSecuriteSociale\":\"%s\",\"matriculeMedecin\":\"%s\"}"
                .formatted(date, numeroSecuriteSociale, matricule);
    }

    /** Date future, à heure fixe, pour programmer une consultation. */
    protected static LocalDateTime dansJours(int jours, int heure) {
        return LocalDate.now().plusDays(jours).atTime(heure, 0);
    }

    protected static <T> T lire(MvcResult resultat, String chemin) throws UnsupportedEncodingException {
        return JsonPath.read(resultat.getResponse().getContentAsString(), chemin);
    }

    protected static long lireNumero(MvcResult resultat, String chemin) throws UnsupportedEncodingException {
        return IntegrationTestSupport.<Number>lire(resultat, chemin).longValue();
    }
}
