package fr.cabinetmedical.api.repository;

import fr.cabinetmedical.api.entity.Utilisateur;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * Accès aux comptes utilisateurs.
 */
public interface UtilisateurRepository extends JpaRepository<Utilisateur, Long> {

    /**
     * Recherche un compte par son login.
     *
     * @param login identifiant de connexion
     * @return le compte s'il existe
     */
    Optional<Utilisateur> findByLogin(String login);

    /**
     * Indique si un login est déjà utilisé.
     *
     * @param login identifiant de connexion
     * @return {@code true} si le compte existe
     */
    boolean existsByLogin(String login);
}
