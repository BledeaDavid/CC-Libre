package fr.cabinetmedical.api.config;

import fr.cabinetmedical.api.entity.Consultation;
import fr.cabinetmedical.api.entity.Medecin;
import fr.cabinetmedical.api.entity.Medicament;
import fr.cabinetmedical.api.entity.Patient;
import fr.cabinetmedical.api.repository.ConsultationRepository;
import fr.cabinetmedical.api.repository.MedecinRepository;
import fr.cabinetmedical.api.repository.MedicamentRepository;
import fr.cabinetmedical.api.repository.PatientRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Crée un jeu de données de démonstration lorsque la base est vide : médecins, patients,
 * médicaments, consultations passées avec leurs prescriptions et consultations programmées.
 * <p>
 * Actif uniquement si {@code app.initialisation.donnees-demo=true}. Les dates sont calculées par
 * rapport au jour courant afin que le planning contienne toujours des consultations à venir.
 * </p>
 */
@Component
@Order(2)
@ConditionalOnProperty(prefix = "app.initialisation", name = "donnees-demo", havingValue = "true")
public class InitialisationDonneesDemo implements ApplicationRunner {

    private static final Logger LOG = LoggerFactory.getLogger(InitialisationDonneesDemo.class);

    private final PatientRepository patientRepository;
    private final MedecinRepository medecinRepository;
    private final MedicamentRepository medicamentRepository;
    private final ConsultationRepository consultationRepository;
    private final Clock horloge;

    /**
     * Crée l'initialiseur.
     *
     * @param patientRepository      accès aux patients
     * @param medecinRepository      accès aux médecins
     * @param medicamentRepository   accès aux médicaments
     * @param consultationRepository accès aux consultations
     * @param horloge                horloge de l'application
     */
    public InitialisationDonneesDemo(PatientRepository patientRepository, MedecinRepository medecinRepository,
                                     MedicamentRepository medicamentRepository,
                                     ConsultationRepository consultationRepository, Clock horloge) {
        this.patientRepository = patientRepository;
        this.medecinRepository = medecinRepository;
        this.medicamentRepository = medicamentRepository;
        this.consultationRepository = consultationRepository;
        this.horloge = horloge;
    }

    /**
     * Crée les données si la base ne contient encore aucun patient.
     *
     * @param args arguments de l'application (non utilisés)
     */
    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (patientRepository.count() > 0) {
            LOG.info("Base déjà alimentée : pas de données de démonstration");
            return;
        }
        List<Medecin> medecins = creerMedecins();
        List<Patient> patients = creerPatients();
        Map<String, Medicament> medicaments = creerMedicaments();
        creerHistorique(patients, medecins, medicaments);
        creerPlanning(patients, medecins);
        LOG.info("Données de démonstration créées : {} médecins, {} patients, {} médicaments, {} consultations",
                medecins.size(), patients.size(), medicaments.size(), consultationRepository.count());
    }

    private List<Medecin> creerMedecins() {
        return medecinRepository.saveAll(List.of(
                new Medecin("MED001", "Sophie Martin"),
                new Medecin("MED002", "Karim Benali"),
                new Medecin("MED003", "Claire Dubois"),
                new Medecin("MED004", "Antoine Leroy")));
    }

    private List<Patient> creerPatients() {
        return patientRepository.saveAll(List.of(
                new Patient("185057512345623", "Jean Dupont"),
                new Patient("279036912345687", "Marie Durand"),
                new Patient("190114410298734", "Lucas Bernard"),
                new Patient("287123305412398", "Camille Petit"),
                new Patient("176081300711245", "Pierre Moreau"),
                new Patient("295026708823411", "Léa Laurent"),
                new Patient("168099203345678", "Michel Simon"),
                new Patient("201047511223344", "Emma Michel"),
                new Patient("182113112887766", "Thomas Lefebvre"),
                new Patient("293065900445566", "Chloé Garcia"),
                new Patient("157124400332211", "André Roux"),
                new Patient("299017501998877", "Inès Fournier")));
    }

    private Map<String, Medicament> creerMedicaments() {
        return medicamentRepository.saveAll(List.of(
                        new Medicament("PARA1000", "Paracétamol 1000 mg, comprimé"),
                        new Medicament("IBU400", "Ibuprofène 400 mg, comprimé"),
                        new Medicament("AMOX500", "Amoxicilline 500 mg, gélule"),
                        new Medicament("OMEP20", "Oméprazole 20 mg, gélule"),
                        new Medicament("SALB100", "Salbutamol 100 µg, suspension pour inhalation"),
                        new Medicament("LEVO75", "Lévothyroxine 75 µg, comprimé"),
                        new Medicament("METF850", "Metformine 850 mg, comprimé"),
                        new Medicament("ATOR20", "Atorvastatine 20 mg, comprimé"),
                        new Medicament("CETI10", "Cétirizine 10 mg, comprimé"),
                        new Medicament("AMLO5", "Amlodipine 5 mg, gélule")))
                .stream()
                .collect(Collectors.toMap(Medicament::getCode, Function.identity()));
    }

    private void creerHistorique(List<Patient> patients, List<Medecin> medecins,
                                 Map<String, Medicament> medicaments) {
        LocalDateTime matin = LocalDate.now(horloge).atTime(9, 0);

        Consultation consultation = passee(matin.minusDays(60), patients.get(0), medecins.get(0));
        consultation.prescrire(medicaments.get("PARA1000"), 3);
        consultation.prescrire(medicaments.get("IBU400"), 2);

        consultation = passee(matin.minusDays(20).withHour(14), patients.get(0), medecins.get(1));
        consultation.prescrire(medicaments.get("AMOX500"), 2);

        consultation = passee(matin.minusDays(45).withHour(10), patients.get(1), medecins.get(0));
        consultation.prescrire(medicaments.get("LEVO75"), 1);

        consultation = passee(matin.minusDays(7).withHour(11), patients.get(1), medecins.get(2));
        consultation.prescrire(medicaments.get("CETI10"), 1);
        consultation.prescrire(medicaments.get("PARA1000"), 2);

        consultation = passee(matin.minusDays(30).withHour(16), patients.get(2), medecins.get(1));
        consultation.prescrire(medicaments.get("SALB100"), 4);

        consultation = passee(matin.minusDays(15).withMinute(30), patients.get(3), medecins.get(3));
        consultation.prescrire(medicaments.get("METF850"), 2);
        consultation.prescrire(medicaments.get("ATOR20"), 1);

        consultation = passee(matin.minusDays(3).withHour(15), patients.get(4), medecins.get(2));
        consultation.prescrire(medicaments.get("OMEP20"), 1);

        consultation = passee(matin.minusDays(90).withHour(8).withMinute(30), patients.get(5), medecins.get(0));
        consultation.prescrire(medicaments.get("AMLO5"), 1);
    }

    private void creerPlanning(List<Patient> patients, List<Medecin> medecins) {
        LocalDateTime maintenant = LocalDateTime.now(horloge);
        LocalDateTime matin = LocalDate.now(horloge).atTime(9, 0);
        programmee(matin.plusDays(2).withHour(10), patients.get(0), medecins.get(0), maintenant);
        programmee(matin.plusDays(5), patients.get(1), medecins.get(1), maintenant);
        programmee(matin.plusDays(7).withHour(14).withMinute(30), patients.get(2), medecins.get(2), maintenant);
        programmee(matin.plusDays(10).withHour(11), patients.get(5), medecins.get(3), maintenant);
        programmee(matin.plusDays(14).withHour(16), patients.get(8), medecins.get(0), maintenant);
    }

    private Consultation passee(LocalDateTime date, Patient patient, Medecin medecin) {
        return consultationRepository.save(Consultation.historique(date, patient, medecin));
    }

    private void programmee(LocalDateTime date, Patient patient, Medecin medecin, LocalDateTime maintenant) {
        consultationRepository.save(Consultation.programmer(date, patient, medecin, maintenant));
    }
}
