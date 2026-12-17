package fr.cabinetmedical.api.repository;

import fr.cabinetmedical.api.entity.Medicament;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * Accès aux données des médicaments.
 */
public interface MedicamentRepository extends RechercheParMotCleRepository<Medicament, String> {

    /**
     * Recherche paginée des médicaments dont le libellé ou le code contient les termes fournis,
     * sans tenir compte de la casse.
     *
     * @param libelle  terme recherché dans le libellé
     * @param code     terme recherché dans le code
     * @param pageable pagination et tri
     * @return la page de médicaments correspondants
     */
    Page<Medicament> findByLibelleContainingIgnoreCaseOrCodeContainingIgnoreCase(
            String libelle, String code, Pageable pageable);

    /**
     * {@inheritDoc}
     * <p>Recherche sur le libellé ou le code.</p>
     */
    @Override
    default Page<Medicament> rechercher(String motCle, Pageable pageable) {
        return findByLibelleContainingIgnoreCaseOrCodeContainingIgnoreCase(motCle, motCle, pageable);
    }
}
