package fr.cabinetmedical.api.config;

import fr.cabinetmedical.api.repository.ConsultationRepository;
import fr.cabinetmedical.api.repository.MedecinRepository;
import fr.cabinetmedical.api.repository.MedicamentRepository;
import fr.cabinetmedical.api.repository.PatientRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Vérifie le jeu de données de démonstration créé au démarrage lorsque
 * {@code app.initialisation.donnees-demo=true}.
 */
@DataJpaTest(showSql = false, properties = "app.initialisation.donnees-demo=true")
@ActiveProfiles("test")
@Import({InitialisationDonneesDemo.class, HorlogeConfig.class})
class InitialisationDonneesDemoTest {

    @Autowired
    private InitialisationDonneesDemo initialisation;
    @Autowired
    private PatientRepository patientRepository;
    @Autowired
    private MedecinRepository medecinRepository;
    @Autowired
    private MedicamentRepository medicamentRepository;
    @Autowired
    private ConsultationRepository consultationRepository;

    @Test
    void leJeuDeDemonstrationEstCreeAuDemarrageEtNEstPasDuplique() {
        initialisation.run(new DefaultApplicationArguments());

        assertThat(medecinRepository.count()).isEqualTo(4);
        assertThat(patientRepository.count()).isEqualTo(12);
        assertThat(medicamentRepository.count()).isEqualTo(10);
        assertThat(consultationRepository.findAll())
                .hasSize(13)
                .filteredOn(consultation -> consultation.estProgrammee(LocalDateTime.now()))
                .hasSize(5);
    }
}
