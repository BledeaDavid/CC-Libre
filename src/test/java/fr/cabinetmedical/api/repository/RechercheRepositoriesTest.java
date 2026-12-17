package fr.cabinetmedical.api.repository;

import fr.cabinetmedical.api.entity.Medecin;
import fr.cabinetmedical.api.entity.Medicament;
import fr.cabinetmedical.api.entity.Patient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests JPA ({@code @DataJpaTest}, base H2 embarquée) des recherches par mot-clé des annuaires.
 */
@DataJpaTest(showSql = false)
@ActiveProfiles("test")
class RechercheRepositoriesTest {

    private static final Pageable PREMIERE_PAGE = PageRequest.of(0, 10, Sort.by("nom"));

    @Autowired
    private TestEntityManager entityManager;
    @Autowired
    private PatientRepository patientRepository;
    @Autowired
    private MedecinRepository medecinRepository;
    @Autowired
    private MedicamentRepository medicamentRepository;

    @BeforeEach
    void alimenterLaBase() {
        entityManager.persist(new Patient("185057512345623", "Jean Dupont"));
        entityManager.persist(new Patient("279036912345687", "Marie Durand"));
        entityManager.persist(new Patient("168099203345678", "Michel Simon"));
        entityManager.persist(new Medecin("MED001", "Sophie Martin"));
        entityManager.persist(new Medecin("MED002", "Karim Benali"));
        entityManager.persist(new Medicament("PARA1000", "Paracétamol 1000 mg"));
        entityManager.persist(new Medicament("IBU400", "Ibuprofène 400 mg"));
        entityManager.flush();
    }

    @Test
    void rechercherUnPatientParNomSansTenirCompteDeLaCasse() {
        assertThat(patientRepository.rechercher("DUPONT", PREMIERE_PAGE))
                .extracting(Patient::getNom)
                .containsExactly("Jean Dupont");
    }

    @Test
    void rechercherUnPatientParNumeroDeSecuriteSocialeSaisiAvecDesEspaces() {
        assertThat(patientRepository.rechercher("2 79 03", PREMIERE_PAGE))
                .extracting(Patient::getNom)
                .containsExactly("Marie Durand");
    }

    @Test
    void tousLesPatientsCorrespondantsSontRetournesDansLOrdreDemande() {
        Page<Patient> page = patientRepository.rechercher("m", PREMIERE_PAGE);

        assertThat(page).extracting(Patient::getNom).containsExactly("Marie Durand", "Michel Simon");
    }

    @Test
    void lesResultatsSontPagines() {
        Page<Patient> page = patientRepository.findAll(PageRequest.of(1, 2, Sort.by("nom")));

        assertThat(page.getTotalElements()).isEqualTo(3);
        assertThat(page.getTotalPages()).isEqualTo(2);
        assertThat(page).extracting(Patient::getNom).containsExactly("Michel Simon");
    }

    @Test
    void rechercherUnMedecinParMatriculeSansTenirCompteDeLaCasse() {
        assertThat(medecinRepository.rechercher("med002", PREMIERE_PAGE))
                .extracting(Medecin::getNom)
                .containsExactly("Karim Benali");
    }

    @Test
    void rechercherUnMedicamentParLibelleOuCode() {
        Pageable parLibelle = PageRequest.of(0, 10, Sort.by("libelle"));

        assertThat(medicamentRepository.rechercher("paracé", parLibelle))
                .extracting(Medicament::getCode)
                .containsExactly("PARA1000");
        assertThat(medicamentRepository.rechercher("ibu", parLibelle))
                .extracting(Medicament::getCode)
                .containsExactly("IBU400");
    }
}
