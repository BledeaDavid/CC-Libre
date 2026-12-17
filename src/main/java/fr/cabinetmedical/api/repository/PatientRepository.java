package fr.cabinetmedical.api.repository;

import fr.cabinetmedical.api.entity.Patient;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * Accès aux données des patients.
 */
public interface PatientRepository extends RechercheParMotCleRepository<Patient, String> {

    /**
     * Recherche paginée des patients dont le nom (sans tenir compte de la casse) ou le numéro de
     * sécurité sociale contient les termes fournis.
     *
     * @param nom                   terme recherché dans le nom
     * @param numeroSecuriteSociale terme recherché dans le numéro de sécurité sociale
     * @param pageable              pagination et tri
     * @return la page de patients correspondants
     */
    Page<Patient> findByNomContainingIgnoreCaseOrNumeroSecuriteSocialeContaining(
            String nom, String numeroSecuriteSociale, Pageable pageable);

    /**
     * {@inheritDoc}
     * <p>Recherche sur le nom ou le numéro de sécurité sociale ; les espaces saisis dans un numéro
     * (« 1 85 05 ... ») sont ignorés.</p>
     */
    @Override
    default Page<Patient> rechercher(String motCle, Pageable pageable) {
        return findByNomContainingIgnoreCaseOrNumeroSecuriteSocialeContaining(
                motCle, motCle.replace(" ", ""), pageable);
    }
}
