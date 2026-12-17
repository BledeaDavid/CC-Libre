package fr.cabinetmedical.api.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.Objects;

/**
 * Médecin du cabinet (entité {@code MEDECIN} du MCD).
 * <p>
 * Le médecin est identifié par son matricule. L'association « Donne » (un médecin donne
 * zéro à plusieurs consultations) est portée par {@link Consultation#getMedecin()}.
 * </p>
 */
@Entity
@Table(name = "medecin")
public class Medecin {

    /** Matricule du médecin (identifiant). */
    @Id
    @Column(name = "matricule", length = 20)
    private String matricule;

    /** Nom du médecin (« NomMED »). */
    @Column(name = "nom_med", nullable = false, length = 100)
    private String nom;

    /** Constructeur réservé à JPA. */
    protected Medecin() {
    }

    /**
     * Crée un médecin.
     *
     * @param matricule matricule (identifiant)
     * @param nom       nom du médecin
     */
    public Medecin(String matricule, String nom) {
        this.matricule = Objects.requireNonNull(matricule, "matricule");
        this.nom = Objects.requireNonNull(nom, "nom");
    }

    /**
     * Retourne le matricule du médecin.
     *
     * @return le matricule du médecin
     */
    public String getMatricule() {
        return matricule;
    }

    /**
     * Retourne le nom du médecin.
     *
     * @return le nom du médecin
     */
    public String getNom() {
        return nom;
    }
}
