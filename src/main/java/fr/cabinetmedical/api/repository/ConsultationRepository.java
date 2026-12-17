package fr.cabinetmedical.api.repository;

import fr.cabinetmedical.api.entity.Consultation;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.Optional;

/**
 * Accès aux données des consultations.
 */
public interface ConsultationRepository extends JpaRepository<Consultation, Long> {

    /**
     * Liste paginée des consultations d'un patient, avec patient et médecin chargés en une requête.
     *
     * @param numeroSecuriteSociale numéro de sécurité sociale du patient
     * @param pageable              pagination et tri
     * @return la page de consultations du patient
     */
    @EntityGraph(attributePaths = {"patient", "medecin"})
    Page<Consultation> findByPatientNumeroSecuriteSociale(String numeroSecuriteSociale, Pageable pageable);

    /**
     * Charge une consultation avec son patient et son médecin.
     *
     * @param numero numéro de la consultation
     * @return la consultation si elle existe
     */
    @EntityGraph(attributePaths = {"patient", "medecin"})
    Optional<Consultation> findWithPatientAndMedecinByNumero(Long numero);

    /**
     * Charge une consultation avec ses prescriptions et les médicaments associés.
     *
     * @param numero numéro de la consultation
     * @return la consultation si elle existe
     */
    @EntityGraph(attributePaths = {"prescriptions", "prescriptions.medicament"})
    Optional<Consultation> findWithPrescriptionsByNumero(Long numero);

    /**
     * Indique si un médecin a déjà une consultation à une date donnée.
     *
     * @param matricule        matricule du médecin
     * @param dateConsultation date et heure du créneau
     * @return {@code true} si le créneau est occupé
     */
    boolean existsByMedecinMatriculeAndDateConsultation(String matricule, LocalDateTime dateConsultation);

    /**
     * Indique si un médecin a déjà une autre consultation à une date donnée.
     *
     * @param matricule        matricule du médecin
     * @param dateConsultation date et heure du créneau
     * @param numero           consultation à exclure de la vérification (celle en cours de modification)
     * @return {@code true} si le créneau est occupé par une autre consultation
     */
    boolean existsByMedecinMatriculeAndDateConsultationAndNumeroNot(String matricule,
                                                                    LocalDateTime dateConsultation,
                                                                    Long numero);
}
