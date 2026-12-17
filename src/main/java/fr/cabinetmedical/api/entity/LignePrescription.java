package fr.cabinetmedical.api.entity;

import java.util.Objects;

/**
 * Ligne d'ordonnance à appliquer à une consultation : un médicament et son nombre de prises.
 * <p>Objet valeur immuable du domaine, validé dès sa construction.</p>
 *
 * @param medicament   médicament prescrit
 * @param nombrePrises nombre de prises (au moins 1)
 */
public record LignePrescription(Medicament medicament, int nombrePrises) {

    /**
     * Valide la ligne de prescription.
     *
     * @throws fr.cabinetmedical.api.exception.RegleMetierException si le nombre de prises est inférieur à 1
     */
    public LignePrescription {
        Objects.requireNonNull(medicament, "medicament");
        Prescription.verifierNombrePrises(nombrePrises);
    }
}
