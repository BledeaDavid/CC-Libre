/**
 * Entités JPA traduisant le modèle conceptuel de données (MCD) du cabinet médical.
 * <ul>
 *   <li>{@link fr.cabinetmedical.api.entity.Patient} : entité PATIENT (N°SS, NomPAT) ;</li>
 *   <li>{@link fr.cabinetmedical.api.entity.Medecin} : entité MEDECIN (Matricule, NomMED) ;</li>
 *   <li>{@link fr.cabinetmedical.api.entity.Medicament} : entité MEDICAMENT (Code, Libellé) ;</li>
 *   <li>{@link fr.cabinetmedical.api.entity.Consultation} : entité CONSULTATION (Numéro, Date)
 *       et associations « Donne » et « Assiste », traduites en clés étrangères (cardinalités 1,1) ;</li>
 *   <li>{@link fr.cabinetmedical.api.entity.Prescription} : association porteuse « Prescrit »
 *       (attribut NB prises), traduite en entité à clé composée.</li>
 * </ul>
 * <p>
 * {@link fr.cabinetmedical.api.entity.DocumentConsultation} (pièces jointes) et
 * {@link fr.cabinetmedical.api.entity.Utilisateur} (comptes de connexion) complètent le modèle
 * pour les besoins de l'API.
 * </p>
 */
package fr.cabinetmedical.api.entity;
