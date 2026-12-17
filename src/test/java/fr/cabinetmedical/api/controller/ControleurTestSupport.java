package fr.cabinetmedical.api.controller;

import fr.cabinetmedical.api.config.CorsProperties;
import fr.cabinetmedical.api.entity.Role;
import fr.cabinetmedical.api.security.GestionnaireErreursSecurite;
import fr.cabinetmedical.api.security.JwtService;
import fr.cabinetmedical.api.security.SecurityConfig;
import fr.cabinetmedical.api.service.AuthService;
import fr.cabinetmedical.api.service.ConsultationService;
import fr.cabinetmedical.api.service.DocumentService;
import fr.cabinetmedical.api.service.MedecinService;
import fr.cabinetmedical.api.service.MedicamentService;
import fr.cabinetmedical.api.service.PatientService;
import fr.cabinetmedical.api.service.PrescriptionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.util.List;
import java.util.Locale;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;

/**
 * Socle des tests de la couche web ({@code @WebMvcTest}) : contrôleurs, validation, gestion des erreurs,
 * filtre de journalisation et configuration de sécurité réels ; services simulés.
 * <p>
 * Toutes les classes de test qui en héritent partagent le même contexte Spring (mis en cache).
 * </p>
 */
@WebMvcTest
@ActiveProfiles("test")
@Import({SecurityConfig.class, GestionnaireErreursSecurite.class})
@EnableConfigurationProperties(CorsProperties.class)
abstract class ControleurTestSupport {

    @Autowired
    protected MockMvc mockMvc;

    @MockitoBean
    protected AuthService authService;
    @MockitoBean
    protected PatientService patientService;
    @MockitoBean
    protected MedecinService medecinService;
    @MockitoBean
    protected MedicamentService medicamentService;
    @MockitoBean
    protected ConsultationService consultationService;
    @MockitoBean
    protected PrescriptionService prescriptionService;
    @MockitoBean
    protected DocumentService documentService;

    /** Requis par la configuration « resource server » ; les jetons sont ici simulés par {@code jwt()}. */
    @MockitoBean
    protected JwtDecoder jwtDecoder;

    /**
     * Simule une requête portant un jeton JWT valide pour un utilisateur du rôle donné.
     *
     * @param role rôle de l'utilisateur connecté
     * @return le post-processeur de requête MockMvc
     */
    protected static RequestPostProcessor connecte(Role role) {
        String login = role.name().toLowerCase(Locale.ROOT);
        return jwt()
                .jwt(jeton -> jeton.subject(login).claim(JwtService.CLAIM_ROLES, List.of(role.name())))
                .authorities(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }
}
