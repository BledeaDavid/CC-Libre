package fr.cabinetmedical.api.repository;

import fr.cabinetmedical.api.entity.Medecin;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * Accès aux données des médecins.
 */
public interface MedecinRepository extends RechercheParMotCleRepository<Medecin, String> {

    /**
     * Recherche paginée des médecins dont le nom ou le matricule contient les termes fournis,
     * sans tenir compte de la casse.
     *
     * @param nom       terme recherché dans le nom
     * @param matricule terme recherché dans le matricule
     * @param pageable  pagination et tri
     * @return la page de médecins correspondants
     */
    Page<Medecin> findByNomContainingIgnoreCaseOrMatriculeContainingIgnoreCase(
            String nom, String matricule, Pageable pageable);

    /**
     * {@inheritDoc}
     * <p>Recherche sur le nom ou le matricule.</p>
     */
    @Override
    default Page<Medecin> rechercher(String motCle, Pageable pageable) {
        return findByNomContainingIgnoreCaseOrMatriculeContainingIgnoreCase(motCle, motCle, pageable);
    }
}
