package fr.cabinetmedical.api.config;

import fr.cabinetmedical.api.entity.Role;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.util.List;

/**
 * Comptes utilisateurs créés au démarrage de l'application ({@code app.initialisation.comptes}).
 * <p>Le jeu de démonstration est piloté séparément par {@code app.initialisation.donnees-demo}
 * (voir {@link InitialisationDonneesDemo}).</p>
 *
 * @param comptes comptes utilisateurs à créer s'ils n'existent pas
 */
@Validated
@ConfigurationProperties(prefix = "app.initialisation")
public record InitialisationProperties(List<@Valid Compte> comptes) {

    /** Copie défensive ; aucun compte si la propriété est absente. */
    public InitialisationProperties {
        comptes = comptes == null ? List.of() : List.copyOf(comptes);
    }

    /**
     * Compte utilisateur à créer.
     *
     * @param login      identifiant de connexion
     * @param motDePasse mot de passe en clair (haché avant enregistrement)
     * @param role       rôle applicatif
     */
    public record Compte(@NotBlank String login, @NotBlank String motDePasse, @NotNull Role role) {

        /**
         * Masque le mot de passe pour qu'il n'apparaisse jamais dans les journaux.
         *
         * @return une représentation textuelle sans le mot de passe
         */
        @Override
        public String toString() {
            return "Compte[login=" + login + ", role=" + role + "]";
        }
    }
}
