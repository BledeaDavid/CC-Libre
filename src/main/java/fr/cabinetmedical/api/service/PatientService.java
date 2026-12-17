package fr.cabinetmedical.api.service;

import fr.cabinetmedical.api.dto.PageResponse;
import fr.cabinetmedical.api.dto.PatientDto;
import org.springframework.data.domain.Pageable;

/**
 * Consultation de l'annuaire des patients.
 */
public interface PatientService {

    /**
     * Liste paginée des patients, avec recherche optionnelle.
     *
     * @param recherche terme recherché dans le nom ou le numéro de sécurité sociale ;
     *                  {@code null} ou vide pour lister tous les patients
     * @param pageable  pagination et tri
     * @return la page de patients
     */
    PageResponse<PatientDto> rechercher(String recherche, Pageable pageable);

    /**
     * Détail d'un patient.
     *
     * @param numeroSecuriteSociale numéro de sécurité sociale
     * @return le patient
     * @throws fr.cabinetmedical.api.exception.RessourceIntrouvableException si le patient n'existe pas
     */
    PatientDto trouver(String numeroSecuriteSociale);
}
