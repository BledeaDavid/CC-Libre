package fr.cabinetmedical.api.entity;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests du contrat {@code equals} / {@code hashCode} de la clé composée de la table {@code prescrit},
 * indispensable au bon fonctionnement d'Hibernate.
 */
class PrescriptionIdTest {

    private final PrescriptionId cle = new PrescriptionId(7L, "PARA1000");

    @Test
    void equalsEtHashCodeSontReflexifsEtComparentLeNumeroEtLeCode() {
        PrescriptionId identique = new PrescriptionId(7L, "PARA1000");

        assertThat(cle).isEqualTo(cle).isEqualTo(identique).hasSameHashCodeAs(identique);
        assertThat(cle.getNumeroConsultation()).isEqualTo(7L);
        assertThat(cle.getCodeMedicament()).isEqualTo("PARA1000");
    }

    @Test
    void equalsDistingueLesClesDifferentesEtLesObjetsDUnAutreType() {
        assertThat(cle)
                .isNotEqualTo(new PrescriptionId(8L, "PARA1000"))
                .isNotEqualTo(new PrescriptionId(7L, "IBU400"))
                .isNotEqualTo(new Object());
    }
}
