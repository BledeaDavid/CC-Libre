package fr.cabinetmedical.api.service.impl;

import fr.cabinetmedical.api.dto.LoginRequest;
import fr.cabinetmedical.api.dto.TokenResponse;
import fr.cabinetmedical.api.security.JwtService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Tests unitaires de {@link AuthServiceImpl}.
 */
@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {

    @Mock
    private AuthenticationManager authenticationManager;
    @Mock
    private JwtService jwtService;

    @InjectMocks
    private AuthServiceImpl service;

    @Test
    void desIdentifiantsValidesProduisentUnJeton() {
        Authentication authentifie = UsernamePasswordAuthenticationToken.authenticated(
                "medecin", null, List.of(new SimpleGrantedAuthority("ROLE_MEDECIN")));
        TokenResponse jeton = new TokenResponse("en-tete.charge.signature", "Bearer", 3600);
        when(authenticationManager.authenticate(any())).thenReturn(authentifie);
        when(jwtService.genererJeton(authentifie)).thenReturn(jeton);

        assertThat(service.authentifier(new LoginRequest("medecin", "medecin123"))).isEqualTo(jeton);

        ArgumentCaptor<Authentication> demande = ArgumentCaptor.forClass(Authentication.class);
        verify(authenticationManager).authenticate(demande.capture());
        assertThat(demande.getValue().getName()).isEqualTo("medecin");
        assertThat(demande.getValue().getCredentials()).isEqualTo("medecin123");
        assertThat(demande.getValue().isAuthenticated()).isFalse();
    }

    @Test
    void unEchecDAuthentificationEstPropageSansEmettreDeJeton() {
        when(authenticationManager.authenticate(any())).thenThrow(new BadCredentialsException("Bad credentials"));
        LoginRequest requete = new LoginRequest("medecin\nfaux", "mauvais");

        assertThatThrownBy(() -> service.authentifier(requete)).isInstanceOf(BadCredentialsException.class);
        verifyNoInteractions(jwtService);
    }
}
