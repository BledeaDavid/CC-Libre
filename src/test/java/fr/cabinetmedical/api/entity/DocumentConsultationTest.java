package fr.cabinetmedical.api.entity;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests du document joint : sa taille est celle de son contenu, et le contenu enregistré ne peut pas
 * être modifié depuis l'extérieur de l'entité.
 */
class DocumentConsultationTest {

    private static final LocalDateTime DATE = LocalDateTime.of(2026, 6, 1, 8, 0);

    private final Consultation consultation = Consultation.historique(DATE.minusDays(1),
            new Patient("185057512345623", "Jean Dupont"), new Medecin("MED001", "Sophie Martin"));

    @Test
    void laTailleEstCelleDuContenu() {
        DocumentConsultation document = new DocumentConsultation(
                consultation, "cr.txt", "text/plain", new byte[]{1, 2, 3}, DATE);

        assertThat(document.getTaille()).isEqualTo(3);
        assertThat(document.getContenu()).containsExactly(1, 2, 3);
    }

    @Test
    void leContenuEnregistreEstProtegeDesModificationsExterieures() {
        byte[] recu = {1, 2, 3};
        DocumentConsultation document = new DocumentConsultation(consultation, "cr.txt", "text/plain", recu, DATE);

        recu[0] = 9;
        document.getContenu()[1] = 9;

        assertThat(document.getContenu()).containsExactly(1, 2, 3);
    }
}
