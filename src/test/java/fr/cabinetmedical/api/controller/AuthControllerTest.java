package fr.cabinetmedical.api.controller;

import fr.cabinetmedical.api.dto.LoginRequest;
import fr.cabinetmedical.api.dto.TokenResponse;
import fr.cabinetmedical.api.entity.Role;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.BadCredentialsException;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Tests web de l'authentification : connexion publique et lecture de l'utilisateur connecté.
 */
class AuthControllerTest extends ControleurTestSupport {

    @Test
    void seConnecterRetourneUnJetonSansAuthentificationPrealable() throws Exception {
        when(authService.authentifier(new LoginRequest("medecin", "medecin123")))
                .thenReturn(new TokenResponse("en-tete.charge.signature", "Bearer", 3600));

        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"login\":\"medecin\",\"motDePasse\":\"medecin123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").value("en-tete.charge.signature"))
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresIn").value(3600));
    }

    @Test
    void desIdentifiantsIncorrectsRetournent401SansPreciserLaCause() throws Exception {
        when(authService.authentifier(any())).thenThrow(new BadCredentialsException("Bad credentials"));

        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"login\":\"medecin\",\"motDePasse\":\"faux\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.title").value("Authentification refusée"))
                .andExpect(jsonPath("$.detail").value("Login ou mot de passe incorrect."));
    }

    @Test
    void desIdentifiantsVidesSontRefusesAvantTouteVerification() throws Exception {
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"login\":\"\",\"motDePasse\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs.login").value("Le login est obligatoire"))
                .andExpect(jsonPath("$.erreurs.motDePasse").value("Le mot de passe est obligatoire"));
        verifyNoInteractions(authService);
    }

    @Test
    void meRetourneLeLoginEtLesRolesDuJeton() throws Exception {
        mockMvc.perform(get("/api/auth/me").with(connecte(Role.MEDECIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.login").value("medecin"))
                .andExpect(jsonPath("$.roles[0]").value("MEDECIN"));
    }
}
