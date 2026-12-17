package fr.cabinetmedical.api.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;

import java.util.Objects;

/**
 * Compte permettant de se connecter à l'API (login / mot de passe).
 * <p>Le mot de passe n'est jamais stocké en clair : seule son empreinte BCrypt est conservée.</p>
 */
@Entity
@Table(name = "utilisateur")
public class Utilisateur {

    /** Identifiant technique. */
    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "utilisateur_seq")
    @SequenceGenerator(name = "utilisateur_seq", sequenceName = "utilisateur_seq", allocationSize = 1)
    @Column(name = "id_utilisateur")
    private Long id;

    /** Identifiant de connexion (unique). */
    @Column(name = "login", nullable = false, unique = true, length = 50)
    private String login;

    /** Empreinte du mot de passe (format {@code {bcrypt}…}). */
    @Column(name = "mot_de_passe", nullable = false, length = 100)
    private String motDePasse;

    /** Rôle applicatif. */
    @Enumerated(EnumType.STRING)
    @Column(name = "role_utilisateur", nullable = false, length = 20)
    private Role role;

    /** Indique si le compte est actif. */
    @Column(name = "actif", nullable = false)
    private boolean actif;

    /** Constructeur réservé à JPA. */
    protected Utilisateur() {
    }

    /**
     * Crée un compte actif.
     *
     * @param login           identifiant de connexion
     * @param motDePasseHache empreinte du mot de passe (jamais le mot de passe en clair)
     * @param role            rôle applicatif
     */
    public Utilisateur(String login, String motDePasseHache, Role role) {
        this.login = Objects.requireNonNull(login, "login");
        this.motDePasse = Objects.requireNonNull(motDePasseHache, "motDePasseHache");
        this.role = Objects.requireNonNull(role, "role");
        this.actif = true;
    }

    /**
     * Retourne l'identifiant de connexion.
     *
     * @return l'identifiant de connexion
     */
    public String getLogin() {
        return login;
    }

    /**
     * Retourne l'empreinte du mot de passe.
     *
     * @return l'empreinte du mot de passe
     */
    public String getMotDePasse() {
        return motDePasse;
    }

    /**
     * Retourne le rôle applicatif.
     *
     * @return le rôle applicatif
     */
    public Role getRole() {
        return role;
    }

    /**
     * Indique si le compte est actif.
     *
     * @return {@code true} si le compte est actif
     */
    public boolean isActif() {
        return actif;
    }
}
