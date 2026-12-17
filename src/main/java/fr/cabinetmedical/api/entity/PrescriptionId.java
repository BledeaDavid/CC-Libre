package fr.cabinetmedical.api.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.io.Serial;
import java.io.Serializable;
import java.util.Objects;

/**
 * Clé primaire composée de l'association « Prescrit » : couple
 * (numéro de consultation, code du médicament).
 * <p>
 * Le numéro est renseigné par {@code @MapsId} depuis la consultation (il peut n'être généré
 * qu'à l'enregistrement de celle-ci) ; sa colonne est donc celle de la jointure. Le code, clé
 * naturelle toujours connue, porte ici sa propre colonne, de même longueur que la clé de
 * {@link Medicament}.
 * </p>
 */
@Embeddable
public class PrescriptionId implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** Numéro de la consultation (colonne {@code numero}, définie par la jointure de {@link Prescription}). */
    private Long numeroConsultation;

    /** Code du médicament. */
    @Column(name = "code", length = Medicament.LONGUEUR_CODE)
    private String codeMedicament;

    /** Constructeur réservé à JPA. */
    protected PrescriptionId() {
    }

    /**
     * Crée une clé de prescription.
     *
     * @param numeroConsultation numéro de la consultation
     * @param codeMedicament     code du médicament
     */
    public PrescriptionId(Long numeroConsultation, String codeMedicament) {
        this.numeroConsultation = numeroConsultation;
        this.codeMedicament = codeMedicament;
    }

    /**
     * Retourne le numéro de la consultation.
     *
     * @return le numéro de la consultation
     */
    public Long getNumeroConsultation() {
        return numeroConsultation;
    }

    /**
     * Retourne le code du médicament.
     *
     * @return le code du médicament
     */
    public String getCodeMedicament() {
        return codeMedicament;
    }

    @Override
    public boolean equals(Object autre) {
        if (this == autre) {
            return true;
        }
        if (autre == null || getClass() != autre.getClass()) {
            return false;
        }
        PrescriptionId cle = (PrescriptionId) autre;
        return Objects.equals(numeroConsultation, cle.numeroConsultation)
                && Objects.equals(codeMedicament, cle.codeMedicament);
    }

    @Override
    public int hashCode() {
        return Objects.hash(numeroConsultation, codeMedicament);
    }
}
