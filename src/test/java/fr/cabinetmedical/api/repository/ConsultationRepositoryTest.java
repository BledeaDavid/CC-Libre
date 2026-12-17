package fr.cabinetmedical.api.repository;

import fr.cabinetmedical.api.entity.Consultation;
import fr.cabinetmedical.api.entity.DocumentConsultation;
import fr.cabinetmedical.api.entity.LignePrescription;
import fr.cabinetmedical.api.entity.Medecin;
import fr.cabinetmedical.api.entity.Medicament;
import fr.cabinetmedical.api.entity.Patient;
import fr.cabinetmedical.api.entity.Prescription;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.ActiveProfiles;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

/**
 * Tests JPA du mapping des consultations, prescriptions et documents, et des requêtes dérivées associées.
 */
@DataJpaTest(showSql = false)
@ActiveProfiles("test")
class ConsultationRepositoryTest {

    private static final String NSS_DUPONT = "185057512345623";

    @Autowired
    private TestEntityManager entityManager;
    @Autowired
    private ConsultationRepository consultationRepository;
    @Autowired
    private DocumentConsultationRepository documentRepository;

    private Patient dupont;
    private Medecin martin;

    @BeforeEach
    void alimenterLaBase() {
        dupont = entityManager.persist(new Patient(NSS_DUPONT, "Jean Dupont"));
        martin = entityManager.persist(new Medecin("MED001", "Sophie Martin"));
        entityManager.persist(new Medicament("PARA1000", "Paracétamol 1000 mg"));
        entityManager.persist(new Medicament("IBU400", "Ibuprofène 400 mg"));
        entityManager.persist(new Medicament("AMOX500", "Amoxicilline 500 mg"));
    }

    @Test
    void lesConsultationsDUnPatientSontPagineesDeLaPlusRecenteALaPlusAncienne() {
        Consultation ancienne = entityManager.persist(consultation(LocalDateTime.of(2026, 1, 10, 9, 0)));
        Consultation recente = entityManager.persist(consultation(LocalDateTime.of(2026, 3, 5, 14, 0)));
        entityManager.flush();
        entityManager.clear();

        Page<Consultation> page = consultationRepository.findByPatientNumeroSecuriteSociale(NSS_DUPONT,
                PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "dateConsultation")));

        assertThat(page).extracting(Consultation::getNumero).containsExactly(recente.getNumero(), ancienne.getNumero());
        assertThat(page.getContent().get(0).getMedecin().getNom()).isEqualTo("Sophie Martin");
    }

    @Test
    void leCreneauDUnMedecinEstDetecteEnExcluantLaConsultationModifiee() {
        LocalDateTime creneau = LocalDateTime.of(2026, 9, 1, 10, 0);
        Consultation consultation = entityManager.persistAndFlush(consultation(creneau));

        assertThat(consultationRepository.existsByMedecinMatriculeAndDateConsultation("MED001", creneau)).isTrue();
        assertThat(consultationRepository.existsByMedecinMatriculeAndDateConsultation(
                "MED001", creneau.plusMinutes(30))).isFalse();
        assertThat(consultationRepository.existsByMedecinMatriculeAndDateConsultationAndNumeroNot(
                "MED001", creneau, consultation.getNumero())).isFalse();
    }

    @Test
    void modifierLaPrescriptionMetAJourLaTablePrescritSansConflitDeCle() {
        Consultation consultation = entityManager.persist(consultation(LocalDateTime.of(2026, 2, 1, 9, 0)));
        consultation.prescrire(entityManager.find(Medicament.class, "PARA1000"), 3);
        consultation.prescrire(entityManager.find(Medicament.class, "IBU400"), 2);
        entityManager.flush();
        entityManager.clear();

        Consultation chargee = consultationRepository.findWithPrescriptionsByNumero(consultation.getNumero())
                .orElseThrow();
        chargee.modifierPrescription(List.of(
                new LignePrescription(entityManager.find(Medicament.class, "IBU400"), 5),
                new LignePrescription(entityManager.find(Medicament.class, "AMOX500"), 1)));
        entityManager.flush();
        entityManager.clear();

        Consultation verifiee = consultationRepository.findWithPrescriptionsByNumero(consultation.getNumero())
                .orElseThrow();
        assertThat(verifiee.getPrescriptions())
                .extracting(Prescription::getCodeMedicament, Prescription::getNombrePrises)
                .containsExactlyInAnyOrder(tuple("IBU400", 5), tuple("AMOX500", 1));
        assertThat(entityManager.getEntityManager()
                .createQuery("select count(p) from Prescription p", Long.class)
                .getSingleResult()).isEqualTo(2L);
    }

    @Test
    void unDocumentNEstAccessibleQueParSaConsultation() {
        Consultation premiere = entityManager.persist(consultation(LocalDateTime.of(2026, 1, 10, 9, 0)));
        Consultation seconde = entityManager.persist(consultation(LocalDateTime.of(2026, 1, 12, 9, 0)));
        DocumentConsultation document = entityManager.persistAndFlush(new DocumentConsultation(premiere,
                "compte-rendu.pdf", "application/pdf", new byte[10], LocalDateTime.of(2026, 1, 10, 9, 30)));

        assertThat(documentRepository.findByIdAndConsultationNumero(document.getId(), premiere.getNumero()))
                .contains(document);
        assertThat(documentRepository.findByIdAndConsultationNumero(document.getId(), seconde.getNumero()))
                .isEmpty();
        assertThat(documentRepository.findByConsultationNumeroOrderByDateAjoutAscIdAsc(premiere.getNumero()))
                .containsExactly(document);
    }

    @Test
    void leContenuDUnDocumentEstEnregistreEnBaseEtSupprimeAvecLui() {
        Consultation consultation = entityManager.persist(consultation(LocalDateTime.of(2026, 1, 10, 9, 0)));
        byte[] contenu = "Compte rendu".getBytes(StandardCharsets.UTF_8);
        Long id = entityManager.persistAndFlush(new DocumentConsultation(consultation, "cr.txt", "text/plain",
                contenu, LocalDateTime.of(2026, 1, 10, 9, 30))).getId();
        entityManager.clear();

        DocumentConsultation relu = documentRepository.findById(id).orElseThrow();
        assertThat(relu.getTaille()).isEqualTo(contenu.length);
        assertThat(relu.getContenu()).isEqualTo(contenu);

        documentRepository.delete(relu);
        entityManager.flush();
        assertThat(entityManager.getEntityManager()
                .createQuery("select count(c) from ContenuDocument c", Long.class)
                .getSingleResult()).isZero();
    }

    private Consultation consultation(LocalDateTime date) {
        return Consultation.historique(date, dupont, martin);
    }
}
