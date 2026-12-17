package fr.cabinetmedical.api.service;

import fr.cabinetmedical.api.dto.MedecinDto;
import fr.cabinetmedical.api.dto.PageResponse;
import org.springframework.data.domain.Pageable;

/**
 * Consultation de l'annuaire des médecins.
 */
public interface MedecinService {

    /**
     * Liste paginée des médecins, avec recherche optionnelle.
     *
     * @param recherche terme recherché dans le nom ou le matricule ;
     *                  {@code null} ou vide pour lister tous les médecins
     * @param pageable  pagination et tri
     * @return la page de médecins
     */
    PageResponse<MedecinDto> rechercher(String recherche, Pageable pageable);

    /**
     * Détail d'un médecin.
     *
     * @param matricule matricule du médecin
     * @return le médecin
     * @throws fr.cabinetmedical.api.exception.RessourceIntrouvableException si le médecin n'existe pas
     */
    MedecinDto trouver(String matricule);
}
