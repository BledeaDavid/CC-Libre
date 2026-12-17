package fr.cabinetmedical.api.config;

import fr.cabinetmedical.api.entity.Utilisateur;
import fr.cabinetmedical.api.repository.UtilisateurRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Crée au démarrage les comptes utilisateurs configurés ({@code app.initialisation.comptes})
 * qui n'existent pas encore. Les mots de passe sont hachés (BCrypt) avant enregistrement.
 * <p>L'opération est idempotente : un compte existant n'est jamais modifié.</p>
 */
@Component
@Order(1)
public class InitialisationComptes implements ApplicationRunner {

    private static final Logger LOG = LoggerFactory.getLogger(InitialisationComptes.class);

    private final InitialisationProperties proprietes;
    private final UtilisateurRepository utilisateurRepository;
    private final PasswordEncoder passwordEncoder;

    /**
     * Crée l'initialiseur.
     *
     * @param proprietes            configuration de l'initialisation
     * @param utilisateurRepository accès aux comptes
     * @param passwordEncoder       encodeur des mots de passe
     */
    public InitialisationComptes(InitialisationProperties proprietes, UtilisateurRepository utilisateurRepository,
                                 PasswordEncoder passwordEncoder) {
        this.proprietes = proprietes;
        this.utilisateurRepository = utilisateurRepository;
        this.passwordEncoder = passwordEncoder;
    }

    /**
     * Crée les comptes manquants.
     *
     * @param args arguments de l'application (non utilisés)
     */
    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        proprietes.comptes().stream()
                .filter(compte -> !utilisateurRepository.existsByLogin(compte.login()))
                .forEach(compte -> {
                    utilisateurRepository.save(new Utilisateur(
                            compte.login(), passwordEncoder.encode(compte.motDePasse()), compte.role()));
                    LOG.info("Compte '{}' créé avec le rôle {}", compte.login(), compte.role());
                });
    }
}
