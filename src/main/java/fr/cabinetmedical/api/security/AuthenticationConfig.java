package fr.cabinetmedical.api.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Authentification par login / mot de passe, utilisée par le service de connexion.
 */
@Configuration(proxyBeanMethods = false)
public class AuthenticationConfig {

    /**
     * Encodeur des mots de passe : BCrypt par défaut, avec préfixe d'algorithme ({@code {bcrypt}})
     * pour permettre une migration ultérieure vers un autre algorithme.
     *
     * @return l'encodeur de mots de passe
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }

    /**
     * Gestionnaire d'authentification vérifiant le login et le mot de passe en base.
     *
     * @param userDetailsService chargement des comptes
     * @param passwordEncoder    encodeur des mots de passe
     * @return le gestionnaire d'authentification
     */
    @Bean
    public AuthenticationManager authenticationManager(UserDetailsService userDetailsService,
                                                       PasswordEncoder passwordEncoder) {
        DaoAuthenticationProvider fournisseur = new DaoAuthenticationProvider(userDetailsService);
        fournisseur.setPasswordEncoder(passwordEncoder);
        return new ProviderManager(fournisseur);
    }
}
