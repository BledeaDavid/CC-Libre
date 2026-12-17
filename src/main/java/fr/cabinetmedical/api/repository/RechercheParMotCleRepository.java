package fr.cabinetmedical.api.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.NoRepositoryBean;

/**
 * Contrat générique des référentiels consultables par mot-clé (patients, médecins, médicaments).
 * <p>
 * Chaque repository concret précise les attributs sur lesquels porte la recherche ; les services
 * peuvent ainsi traiter tous les référentiels de façon uniforme.
 * </p>
 *
 * @param <E> type de l'entité
 * @param <I> type de l'identifiant
 */
@NoRepositoryBean
public interface RechercheParMotCleRepository<E, I> extends JpaRepository<E, I> {

    /**
     * Recherche paginée des entités correspondant à un mot-clé.
     *
     * @param motCle   terme recherché (non vide)
     * @param pageable pagination et tri
     * @return la page d'entités correspondantes
     */
    Page<E> rechercher(String motCle, Pageable pageable);
}
