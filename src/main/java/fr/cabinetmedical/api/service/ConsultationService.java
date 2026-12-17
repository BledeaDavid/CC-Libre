package fr.cabinetmedical.api.service;

import fr.cabinetmedical.api.dto.ConsultationDto;
import fr.cabinetmedical.api.dto.ConsultationRequest;
import fr.cabinetmedical.api.dto.PageResponse;
import org.springframework.data.domain.Pageable;

/**
 * Gestion des consultations et du planning.
 */
public interface ConsultationService {

    /**
     * Liste paginée des consultations d'un patient.
     *
     * @param numeroSecuriteSociale numéro de sécurité sociale du patient
     * @param pageable              pagination et tri
     * @return la page de consultations
     * @throws fr.cabinetmedical.api.exception.RessourceIntrouvableException si le patient n'existe pas
     */
    PageResponse<ConsultationDto> listerParPatient(String numeroSecuriteSociale, Pageable pageable);

    /**
     * Détail d'une consultation.
     *
     * @param numero numéro de la consultation
     * @return la consultation
     * @throws fr.cabinetmedical.api.exception.RessourceIntrouvableException si elle n'existe pas
     */
    ConsultationDto trouver(Long numero);

    /**
     * Programme une nouvelle consultation, à une date future.
     *
     * @param requete date, patient et médecin
     * @return la consultation créée
     * @throws fr.cabinetmedical.api.exception.RessourceIntrouvableException si le patient ou le médecin n'existe pas
     * @throws fr.cabinetmedical.api.exception.RegleMetierException          si la date n'est pas future
     * @throws fr.cabinetmedical.api.exception.ConflitException              si le médecin n'est pas disponible
     */
    ConsultationDto programmer(ConsultationRequest requete);

    /**
     * Modifie une consultation programmée (à venir).
     *
     * @param numero  numéro de la consultation
     * @param requete nouvelles date, patient et médecin
     * @return la consultation modifiée
     * @throws fr.cabinetmedical.api.exception.RessourceIntrouvableException si une ressource n'existe pas
     * @throws fr.cabinetmedical.api.exception.ConflitException              si la consultation a déjà eu lieu
     *                                                                       ou si le médecin n'est pas disponible
     * @throws fr.cabinetmedical.api.exception.RegleMetierException          si la nouvelle date n'est pas future
     */
    ConsultationDto modifier(Long numero, ConsultationRequest requete);

    /**
     * Supprime une consultation programmée (à venir), avec ses prescriptions et documents joints.
     *
     * @param numero numéro de la consultation
     * @throws fr.cabinetmedical.api.exception.RessourceIntrouvableException si elle n'existe pas
     * @throws fr.cabinetmedical.api.exception.ConflitException              si elle a déjà eu lieu
     */
    void supprimer(Long numero);
}
