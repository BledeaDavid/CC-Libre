package fr.cabinetmedical.api.entity;

import fr.cabinetmedical.api.exception.RegleMetierException;
import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.Table;

/**
 * Prescription d'un médicament lors d'une consultation : association porteuse « Prescrit »
 * du MCD, avec son attribut « NB prises ».
 * <p>
 * L'association (0,n)-(0,n) entre {@link Consultation} et {@link Medicament} portant une
 * donnée, elle est traduite par une entité dont la clé primaire est composée des clés des
 * deux entités associées ({@link PrescriptionId}) : le numéro de consultation est renseigné
 * via {@link MapsId}, le code du médicament est repris du médicament à la création.
 * Son cycle de vie est piloté par la consultation, racine de l'agrégat : les instances sont
 * créées et modifiées uniquement au travers de {@link Consultation#prescrire},
 * {@link Consultation#creerPrescription} et {@link Consultation#modifierPrescription}.
 * </p>
 */
@Entity
@Table(name = "prescrit")
public class Prescription {

    /** Clé composée (numéro de consultation, code médicament). */
    @EmbeddedId
    private PrescriptionId id;

    /** Consultation au cours de laquelle le médicament est prescrit. */
    @MapsId("numeroConsultation")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "numero")
    private Consultation consultation;

    /**
     * Médicament prescrit. La colonne {@code code} est écrite par la clé {@link PrescriptionId},
     * d'où une jointure en lecture seule (qui crée bien la clé étrangère vers {@code medicament}).
     */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "code", insertable = false, updatable = false)
    private Medicament medicament;

    /** Nombre de prises (« NB prises »). */
    @Column(name = "nb_prises", nullable = false)
    private int nombrePrises;

    /** Constructeur réservé à JPA. */
    protected Prescription() {
    }

    /**
     * Crée une prescription ; réservé à la consultation (racine d'agrégat).
     *
     * @param consultation consultation concernée
     * @param medicament   médicament prescrit
     * @param nombrePrises nombre de prises (au moins 1)
     */
    Prescription(Consultation consultation, Medicament medicament, int nombrePrises) {
        this.id = new PrescriptionId(consultation.getNumero(), medicament.getCode());
        this.consultation = consultation;
        this.medicament = medicament;
        this.nombrePrises = verifierNombrePrises(nombrePrises);
    }

    /**
     * Modifie le nombre de prises.
     *
     * @param nouveauNombrePrises nombre de prises (au moins 1)
     */
    void modifierNombrePrises(int nouveauNombrePrises) {
        this.nombrePrises = verifierNombrePrises(nouveauNombrePrises);
    }

    /**
     * Vérifie qu'un nombre de prises est valide.
     *
     * @param nombrePrises valeur à vérifier
     * @return la valeur vérifiée
     * @throws RegleMetierException si la valeur est inférieure à 1
     */
    static int verifierNombrePrises(int nombrePrises) {
        if (nombrePrises < 1) {
            throw new RegleMetierException("Le nombre de prises doit être supérieur ou égal à 1");
        }
        return nombrePrises;
    }

    /**
     * Retourne le code du médicament prescrit (lu dans la clé, sans charger le médicament).
     *
     * @return le code du médicament prescrit (lu dans la clé, sans charger le médicament)
     */
    public String getCodeMedicament() {
        return id.getCodeMedicament();
    }

    /**
     * Retourne le médicament prescrit.
     *
     * @return le médicament prescrit
     */
    public Medicament getMedicament() {
        return medicament;
    }

    /**
     * Retourne le nombre de prises.
     *
     * @return le nombre de prises
     */
    public int getNombrePrises() {
        return nombrePrises;
    }
}
