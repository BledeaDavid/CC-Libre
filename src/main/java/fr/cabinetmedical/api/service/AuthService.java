package fr.cabinetmedical.api.service;

import fr.cabinetmedical.api.dto.LoginRequest;
import fr.cabinetmedical.api.dto.TokenResponse;

/**
 * Authentification des utilisateurs de l'API.
 */
public interface AuthService {

    /**
     * Vérifie les identifiants et délivre un jeton JWT.
     *
     * @param requete login et mot de passe
     * @return le jeton d'accès
     * @throws org.springframework.security.core.AuthenticationException si les identifiants sont invalides
     */
    TokenResponse authentifier(LoginRequest requete);
}
