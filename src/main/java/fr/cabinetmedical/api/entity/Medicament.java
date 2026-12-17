package fr.cabinetmedical.api.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.Objects;

/**
 * Médicament référencé par le cabinet (entité {@code MEDICAMENT} du MCD).
 * <p>
 * Un médicament peut être prescrit lors de zéro à plusieurs consultations
 * (association « Prescrit », voir {@link Prescription}).
 * </p>
 */
@Entity
@Table(name = "medicament")
public class Medicament {

    /** Longueur maximale du code, reprise par la clé étrangère de {@link PrescriptionId}. */
    public static final int LONGUEUR_CODE = 20;

    /** Code du médicament (identifiant). */
    @Id
    @Column(name = "code", length = LONGUEUR_CODE)
    private String code;

    /** Libellé du médicament. */
    @Column(name = "libelle", nullable = false, length = 150)
    private String libelle;

    /** Constructeur réservé à JPA. */
    protected Medicament() {
    }

    /**
     * Crée un médicament.
     *
     * @param code    code (identifiant)
     * @param libelle libellé du médicament
     */
    public Medicament(String code, String libelle) {
        this.code = Objects.requireNonNull(code, "code");
        this.libelle = Objects.requireNonNull(libelle, "libelle");
    }

    /**
     * Retourne le code du médicament.
     *
     * @return le code du médicament
     */
    public String getCode() {
        return code;
    }

    /**
     * Retourne le libellé du médicament.
     *
     * @return le libellé du médicament
     */
    public String getLibelle() {
        return libelle;
    }
}
