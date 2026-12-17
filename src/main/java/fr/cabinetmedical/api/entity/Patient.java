package fr.cabinetmedical.api.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.Objects;

/**
 * Patient du cabinet médical (entité {@code PATIENT} du MCD).
 * <p>
 * Le patient est identifié par son numéro de sécurité sociale (N°SS). L'association
 * « Assiste » (un patient assiste à une ou plusieurs consultations) est portée par
 * {@link Consultation#getPatient()} : la clé étrangère est placée dans la table
 * {@code consultation}, côté cardinalité 1,1.
 * </p>
 */
@Entity
@Table(name = "patient")
public class Patient {

    /** Numéro de sécurité sociale, identifiant naturel (« N°SS »). */
    @Id
    @Column(name = "num_ss", length = 15)
    private String numeroSecuriteSociale;

    /** Nom du patient (« NomPAT »). */
    @Column(name = "nom_pat", nullable = false, length = 100)
    private String nom;

    /** Constructeur réservé à JPA. */
    protected Patient() {
    }

    /**
     * Crée un patient.
     *
     * @param numeroSecuriteSociale numéro de sécurité sociale (identifiant)
     * @param nom                   nom du patient
     */
    public Patient(String numeroSecuriteSociale, String nom) {
        this.numeroSecuriteSociale = Objects.requireNonNull(numeroSecuriteSociale, "numeroSecuriteSociale");
        this.nom = Objects.requireNonNull(nom, "nom");
    }

    /**
     * Retourne le numéro de sécurité sociale du patient.
     *
     * @return le numéro de sécurité sociale du patient
     */
    public String getNumeroSecuriteSociale() {
        return numeroSecuriteSociale;
    }

    /**
     * Retourne le nom du patient.
     *
     * @return le nom du patient
     */
    public String getNom() {
        return nom;
    }
}
