package fr.cabinetmedical.api.service.impl;

import fr.cabinetmedical.api.dto.LoginRequest;
import fr.cabinetmedical.api.dto.TokenResponse;
import fr.cabinetmedical.api.security.JwtService;
import fr.cabinetmedical.api.service.AuthService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.stereotype.Service;

/**
 * Implémentation de l'authentification : vérification des identifiants par Spring Security
 * puis émission d'un jeton JWT. Les tentatives échouées sont tracées (sans le mot de passe).
 */
@Service
public class AuthServiceImpl implements AuthService {

    private static final Logger LOG = LoggerFactory.getLogger(AuthServiceImpl.class);

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    /**
     * Crée le service.
     *
     * @param authenticationManager gestionnaire d'authentification
     * @param jwtService            émission des jetons
     */
    public AuthServiceImpl(AuthenticationManager authenticationManager, JwtService jwtService) {
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
    }

    @Override
    public TokenResponse authentifier(LoginRequest requete) {
        try {
            Authentication authentification = authenticationManager.authenticate(
                    UsernamePasswordAuthenticationToken.unauthenticated(requete.login(), requete.motDePasse()));
            LOG.info("Connexion réussie de '{}'", authentification.getName());
            return jwtService.genererJeton(authentification);
        } catch (AuthenticationException e) {
            LOG.warn("Échec de connexion pour le login '{}' : {}", neutraliser(requete.login()),
                    e.getClass().getSimpleName());
            throw e;
        }
    }

    /**
     * Neutralise les retours à la ligne d'une saisie utilisateur avant journalisation
     * (prévention de l'injection de fausses lignes dans les journaux).
     */
    private static String neutraliser(String saisie) {
        return saisie.replaceAll("[\\r\\n\\t]", "_");
    }
}
