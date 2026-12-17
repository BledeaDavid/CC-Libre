package fr.cabinetmedical.api.security;

import fr.cabinetmedical.api.repository.UtilisateurRepository;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Chargement des comptes utilisateurs pour Spring Security, à partir de la table {@code utilisateur}.
 */
@Service
public class UtilisateurDetailsService implements UserDetailsService {

    private final UtilisateurRepository utilisateurRepository;

    /**
     * Crée le service.
     *
     * @param utilisateurRepository accès aux comptes
     */
    public UtilisateurDetailsService(UtilisateurRepository utilisateurRepository) {
        this.utilisateurRepository = utilisateurRepository;
    }

    /**
     * Charge un compte par son login.
     *
     * @param login identifiant de connexion
     * @return le compte, avec son empreinte de mot de passe et son rôle
     * @throws UsernameNotFoundException si le login est inconnu
     */
    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String login) {
        return utilisateurRepository.findByLogin(login)
                .map(utilisateur -> User.withUsername(utilisateur.getLogin())
                        .password(utilisateur.getMotDePasse())
                        .roles(utilisateur.getRole().name())
                        .disabled(!utilisateur.isActif())
                        .build())
                .orElseThrow(() -> new UsernameNotFoundException("Utilisateur inconnu"));
    }
}
