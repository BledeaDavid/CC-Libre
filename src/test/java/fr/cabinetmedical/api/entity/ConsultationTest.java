package fr.cabinetmedical.api.entity;

import fr.cabinetmedical.api.exception.ConflitException;
import fr.cabinetmedical.api.exception.RegleMetierException;
import fr.cabinetmedical.api.exception.RessourceIntrouvableException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

/**
 * Tests unitaires des règles métier portées par l'entité {@link Consultation} (sans Spring ni base de données).
 */
class ConsultationTest {

    private static final LocalDateTime MAINTENANT = LocalDateTime.of(2026, 6, 1, 8, 0);

    private final Patient patient = new Patient("185057512345623", "Jean Dupont");
    private final Medecin medecin = new Medecin("MED001", "Sophie Martin");
    private final Medicament paracetamol = new Medicament("PARA1000", "Paracétamol 1000 mg");
    private final Medicament ibuprofene = new Medicament("IBU400", "Ibuprofène 400 mg");
    private final Medicament amoxicilline = new Medicament("AMOX500", "Amoxicilline 500 mg");

    @Nested
    @DisplayName("Planning")
    class Planning {

        @Test
        void programmerUneConsultationFutureTronqueLaDateALaMinute() {
            Consultation consultation = Consultation.programmer(
                    LocalDateTime.of(2026, 6, 15, 10, 30, 42), patient, medecin, MAINTENANT);

            assertThat(consultation.getDateConsultation()).isEqualTo(LocalDateTime.of(2026, 6, 15, 10, 30));
            assertThat(consultation.getPatient()).isSameAs(patient);
            assertThat(consultation.getMedecin()).isSameAs(medecin);
            assertThat(consultation.estProgrammee(MAINTENANT)).isTrue();
            assertThat(consultation.getPrescriptions()).isEmpty();
        }

        @Test
        void programmerDansLePasseOuALInstantPresentEstRefuse() {
            LocalDateTime hier = MAINTENANT.minusDays(1);

            assertThatThrownBy(() -> Consultation.programmer(hier, patient, medecin, MAINTENANT))
                    .isInstanceOf(RegleMetierException.class)
                    .hasMessageContaining("postérieure");
            assertThatThrownBy(() -> Consultation.programmer(MAINTENANT, patient, medecin, MAINTENANT))
                    .isInstanceOf(RegleMetierException.class);
        }

        @Test
        void replanifierUneConsultationFutureRemplaceDatePatientEtMedecin() {
            Consultation consultation = Consultation.programmer(MAINTENANT.plusDays(3), patient, medecin, MAINTENANT);
            Patient autrePatient = new Patient("279036912345687", "Marie Durand");
            Medecin autreMedecin = new Medecin("MED002", "Karim Benali");

            consultation.replanifier(MAINTENANT.plusDays(5), autrePatient, autreMedecin, MAINTENANT);

            assertThat(consultation.getDateConsultation()).isEqualTo(MAINTENANT.plusDays(5));
            assertThat(consultation.getPatient()).isSameAs(autrePatient);
            assertThat(consultation.getMedecin()).isSameAs(autreMedecin);
        }

        @Test
        void replanifierVersUneDatePasseeEstRefuse() {
            Consultation consultation = Consultation.programmer(MAINTENANT.plusDays(3), patient, medecin, MAINTENANT);
            LocalDateTime hier = MAINTENANT.minusDays(1);

            assertThatThrownBy(() -> consultation.replanifier(hier, patient, medecin, MAINTENANT))
                    .isInstanceOf(RegleMetierException.class);
            assertThat(consultation.getDateConsultation()).isEqualTo(MAINTENANT.plusDays(3));
        }

        @Test
        void uneConsultationPasseeNePeutEtreNiModifieeNiSupprimee() {
            Consultation passee = Consultation.historique(MAINTENANT.minusDays(3), patient, medecin);
            LocalDateTime demain = MAINTENANT.plusDays(1);

            assertThat(passee.estProgrammee(MAINTENANT)).isFalse();
            assertThatThrownBy(() -> passee.replanifier(demain, patient, medecin, MAINTENANT))
                    .isInstanceOf(ConflitException.class)
                    .hasMessageContaining("a déjà eu lieu")
                    .hasMessageContaining("modifiée");
            assertThatThrownBy(() -> passee.verifierSupprimable(MAINTENANT))
                    .isInstanceOf(ConflitException.class)
                    .hasMessageContaining("supprimée");
        }

        @Test
        void uneConsultationFutureEstSupprimable() {
            Consultation future = Consultation.programmer(MAINTENANT.plusHours(2), patient, medecin, MAINTENANT);

            assertThatCode(() -> future.verifierSupprimable(MAINTENANT)).doesNotThrowAnyException();
        }
    }

    @Nested
    @DisplayName("Prescription")
    class Prescriptions {

        private final Consultation consultation = Consultation.historique(MAINTENANT.minusDays(1), patient, medecin);

        @Test
        void prescrireDeuxFoisLeMemeMedicamentMetAJourLeNombreDePrises() {
            consultation.prescrire(paracetamol, 3);
            consultation.prescrire(paracetamol, 2);

            assertThat(consultation.getPrescriptions())
                    .extracting(Prescription::getCodeMedicament, Prescription::getNombrePrises)
                    .containsExactly(tuple("PARA1000", 2));
        }

        @Test
        void creerUnePrescriptionAjouteLesMedicaments() {
            consultation.creerPrescription(List.of(
                    new LignePrescription(paracetamol, 3),
                    new LignePrescription(ibuprofene, 2)));

            assertThat(consultation.getPrescriptions())
                    .extracting(Prescription::getCodeMedicament, Prescription::getNombrePrises)
                    .containsExactlyInAnyOrder(tuple("PARA1000", 3), tuple("IBU400", 2));
        }

        @Test
        void uneConsultationNePeutPasAvoirDeuxPrescriptions() {
            consultation.prescrire(paracetamol, 3);
            List<LignePrescription> lignes = List.of(new LignePrescription(ibuprofene, 1));

            assertThatThrownBy(() -> consultation.creerPrescription(lignes))
                    .isInstanceOf(ConflitException.class)
                    .hasMessage("Cette consultation a déjà une prescription : modifiez-la");
            assertThat(consultation.getPrescriptions())
                    .extracting(Prescription::getCodeMedicament)
                    .containsExactly("PARA1000");
        }

        @Test
        void unePrescriptionCreeeContientAuMoinsUnMedicament() {
            List<LignePrescription> aucuneLigne = List.of();

            assertThatThrownBy(() -> consultation.creerPrescription(aucuneLigne))
                    .isInstanceOf(RegleMetierException.class)
                    .hasMessage("Une prescription doit contenir au moins un médicament");
        }

        @Test
        void seuleUnePrescriptionExistantePeutEtreModifiee() {
            List<LignePrescription> lignes = List.of(new LignePrescription(paracetamol, 3));

            assertThatThrownBy(() -> consultation.modifierPrescription(lignes))
                    .isInstanceOf(RessourceIntrouvableException.class)
                    .hasMessage("Cette consultation n'a pas encore de prescription : créez-la");
            assertThat(consultation.getPrescriptions()).isEmpty();
        }

        @Test
        void modifierLaPrescriptionAjouteModifieEtRetireDesMedicaments() {
            consultation.prescrire(paracetamol, 3);
            consultation.prescrire(ibuprofene, 2);

            consultation.modifierPrescription(List.of(
                    new LignePrescription(ibuprofene, 4),
                    new LignePrescription(amoxicilline, 1)));

            assertThat(consultation.getPrescriptions())
                    .extracting(Prescription::getCodeMedicament, Prescription::getNombrePrises)
                    .containsExactlyInAnyOrder(tuple("IBU400", 4), tuple("AMOX500", 1));
        }

        @Test
        void uneListeVideSupprimeTousLesMedicamentsPrescrits() {
            consultation.prescrire(paracetamol, 3);

            consultation.modifierPrescription(List.of());

            assertThat(consultation.getPrescriptions()).isEmpty();
        }

        @Test
        void unMedicamentEnDoubleEstRefuseSansModifierLaPrescription() {
            consultation.prescrire(paracetamol, 3);
            List<LignePrescription> lignes = List.of(
                    new LignePrescription(ibuprofene, 1),
                    new LignePrescription(ibuprofene, 2));

            assertThatThrownBy(() -> consultation.modifierPrescription(lignes))
                    .isInstanceOf(RegleMetierException.class)
                    .hasMessage("Le médicament IBU400 est prescrit plusieurs fois");
            assertThat(consultation.getPrescriptions())
                    .extracting(Prescription::getCodeMedicament)
                    .containsExactly("PARA1000");
        }

        @Test
        void unNombreDePrisesInferieurAUnEstRefuse() {
            assertThatThrownBy(() -> new LignePrescription(paracetamol, 0))
                    .isInstanceOf(RegleMetierException.class)
                    .hasMessage("Le nombre de prises doit être supérieur ou égal à 1");
            assertThatThrownBy(() -> consultation.prescrire(paracetamol, -1))
                    .isInstanceOf(RegleMetierException.class);
            assertThat(consultation.getPrescriptions()).isEmpty();
        }

        @Test
        void laPrescriptionNEstModifiableQueParLaConsultation() {
            List<Prescription> prescriptions = consultation.getPrescriptions();

            assertThatThrownBy(prescriptions::clear).isInstanceOf(UnsupportedOperationException.class);
        }
    }
}
