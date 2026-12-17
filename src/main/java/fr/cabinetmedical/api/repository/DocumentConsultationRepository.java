package fr.cabinetmedical.api.repository;

import fr.cabinetmedical.api.entity.DocumentConsultation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/**
 * Accès aux métadonnées des documents joints aux consultations.
 */
public interface DocumentConsultationRepository extends JpaRepository<DocumentConsultation, Long> {

    /**
     * Liste les documents d'une consultation, du plus ancien au plus récent.
     *
     * @param numero numéro de la consultation
     * @return les documents joints
     */
    List<DocumentConsultation> findByConsultationNumeroOrderByDateAjoutAscIdAsc(Long numero);

    /**
     * Recherche un document en vérifiant qu'il appartient bien à la consultation indiquée.
     *
     * @param id     identifiant du document
     * @param numero numéro de la consultation
     * @return le document s'il existe et appartient à la consultation
     */
    Optional<DocumentConsultation> findByIdAndConsultationNumero(Long id, Long numero);
}
