package fr.cabinetmedical.api.entity;

import fr.cabinetmedical.api.exception.ConflitException;
import fr.cabinetmedical.api.exception.RegleMetierException;
import fr.cabinetmedical.api.exception.RessourceIntrouvableException;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Consultation médicale (entité {@code CONSULTATION} du MCD).
 * <p>
 * Une consultation est donnée par un médecin (association « Donne », cardinalité 1,1)
 * à un patient (association « Assiste », cardinalité 1,1) et peut donner lieu à la
 * prescription de médicaments (association porteuse « Prescrit », cardinalité 0,n).
 * </p>
 * <p>
 * Cette classe est la racine d'agrégat des prescriptions et porte ses propres règles métier
 * (principe <em>Tell, don't ask</em>) : les services lui demandent d'agir
 * ({@link #replanifier}, {@link #creerPrescription}, {@link #modifierPrescription}…) au lieu de manipuler son état.
 * Seule une consultation <em>programmée</em>, c'est-à-dire dont la date est future,
 * peut être modifiée ou supprimée. Les dates sont normalisées à la minute.
 * </p>
 */
@Entity
@Table(name = "consultation")
public class Consultation {

    /** Numéro de la consultation (identifiant généré par une séquence). */
    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "consultation_seq")
    @SequenceGenerator(name = "consultation_seq", sequenceName = "consultation_seq", allocationSize = 1)
    @Column(name = "numero")
    private Long numero;

    /** Date et heure de la consultation (« Date » du MCD). */
    @Column(name = "date_consultation", nullable = false)
    private LocalDateTime dateConsultation;

    /** Patient assistant à la consultation (association « Assiste »). */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "num_ss", nullable = false)
    private Patient patient;

    /** Médecin donnant la consultation (association « Donne »). */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "matricule", nullable = false)
    private Medecin medecin;

    /** Médicaments prescrits (association « Prescrit »), dont le cycle de vie suit la consultation. */
    @OneToMany(mappedBy = "consultation", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Prescription> prescriptions = new ArrayList<>();

    /** Version utilisée pour le verrouillage optimiste (modifications concurrentes). */
    @Version
    @Column(name = "version")
    private Long version;

    /** Constructeur réservé à JPA. */
    protected Consultation() {
    }

    private Consultation(LocalDateTime dateConsultation, Patient patient, Medecin medecin) {
        this.dateConsultation = normaliser(dateConsultation);
        this.patient = Objects.requireNonNull(patient, "patient");
        this.medecin = Objects.requireNonNull(medecin, "medecin");
    }

    /**
     * Programme une nouvelle consultation.
     *
     * @param date       date et heure souhaitées
     * @param patient    patient concerné
     * @param medecin    médecin consulté
     * @param maintenant date et heure courantes
     * @return la consultation programmée (non encore persistée)
     * @throws RegleMetierException si la date n'est pas dans le futur
     */
    public static Consultation programmer(LocalDateTime date, Patient patient, Medecin medecin,
                                          LocalDateTime maintenant) {
        exigerDateFuture(date, maintenant);
        return new Consultation(date, patient, medecin);
    }

    /**
     * Enregistre une consultation ayant déjà eu lieu (reprise d'historique, jeu de démonstration).
     *
     * @param date    date et heure de la consultation
     * @param patient patient concerné
     * @param medecin médecin consulté
     * @return la consultation (non encore persistée)
     */
    public static Consultation historique(LocalDateTime date, Patient patient, Medecin medecin) {
        return new Consultation(date, patient, medecin);
    }

    /**
     * Modifie une consultation programmée : date, patient et médecin.
     *
     * @param nouvelleDate   nouvelle date (future)
     * @param nouveauPatient patient concerné
     * @param nouveauMedecin médecin consulté
     * @param maintenant     date et heure courantes
     * @throws ConflitException     si la consultation a déjà eu lieu
     * @throws RegleMetierException si la nouvelle date n'est pas dans le futur
     */
    public void replanifier(LocalDateTime nouvelleDate, Patient nouveauPatient, Medecin nouveauMedecin,
                            LocalDateTime maintenant) {
        exigerProgrammee(maintenant, "modifiée");
        exigerDateFuture(nouvelleDate, maintenant);
        this.dateConsultation = normaliser(nouvelleDate);
        this.patient = Objects.requireNonNull(nouveauPatient, "patient");
        this.medecin = Objects.requireNonNull(nouveauMedecin, "medecin");
    }

    /**
     * Vérifie que la consultation peut être supprimée (annulation d'un rendez-vous futur).
     *
     * @param maintenant date et heure courantes
     * @throws ConflitException si la consultation a déjà eu lieu
     */
    public void verifierSupprimable(LocalDateTime maintenant) {
        exigerProgrammee(maintenant, "supprimée");
    }

    /**
     * Indique si la consultation est programmée, c'est-à-dire à venir.
     *
     * @param maintenant date et heure courantes
     * @return {@code true} si la consultation est dans le futur
     */
    public boolean estProgrammee(LocalDateTime maintenant) {
        return dateConsultation.isAfter(maintenant);
    }

    /**
     * Prescrit un médicament ; s'il est déjà prescrit, son nombre de prises est mis à jour.
     *
     * @param medicament   médicament à prescrire
     * @param nombrePrises nombre de prises (au moins 1)
     * @throws RegleMetierException si le nombre de prises est inférieur à 1
     */
    public void prescrire(Medicament medicament, int nombrePrises) {
        Objects.requireNonNull(medicament, "medicament");
        trouverPrescription(medicament.getCode()).ifPresentOrElse(
                prescription -> prescription.modifierNombrePrises(nombrePrises),
                () -> prescriptions.add(new Prescription(this, medicament, nombrePrises)));
    }

    /**
     * Crée la prescription d'une consultation qui n'en a pas encore.
     *
     * @param lignes lignes de la prescription (au moins une)
     * @throws ConflitException     si la consultation a déjà une prescription
     * @throws RegleMetierException si la liste est vide ou si un même médicament apparaît plusieurs fois
     */
    public void creerPrescription(Collection<LignePrescription> lignes) {
        if (!prescriptions.isEmpty()) {
            throw new ConflitException("Cette consultation a déjà une prescription : modifiez-la");
        }
        if (Objects.requireNonNull(lignes, "lignes").isEmpty()) {
            throw new RegleMetierException("Une prescription doit contenir au moins un médicament");
        }
        remplacerPrescriptions(lignes);
    }

    /**
     * Modifie la prescription existante : les médicaments absents de la liste sont retirés,
     * les médicaments déjà prescrits sont mis à jour et les nouveaux ajoutés.
     * Une liste vide supprime la prescription.
     *
     * @param lignes nouvelles lignes de prescription
     * @throws RessourceIntrouvableException si la consultation n'a pas encore de prescription
     * @throws RegleMetierException          si un même médicament apparaît plusieurs fois
     */
    public void modifierPrescription(Collection<LignePrescription> lignes) {
        if (prescriptions.isEmpty()) {
            throw new RessourceIntrouvableException("Cette consultation n'a pas encore de prescription : créez-la");
        }
        remplacerPrescriptions(lignes);
    }

    private void remplacerPrescriptions(Collection<LignePrescription> lignes) {
        Map<String, LignePrescription> lignesParCode = indexerSansDoublon(lignes);
        prescriptions.removeIf(prescription -> !lignesParCode.containsKey(prescription.getCodeMedicament()));
        lignesParCode.values().forEach(ligne -> prescrire(ligne.medicament(), ligne.nombrePrises()));
    }

    private Optional<Prescription> trouverPrescription(String codeMedicament) {
        return prescriptions.stream()
                .filter(prescription -> prescription.getCodeMedicament().equals(codeMedicament))
                .findFirst();
    }

    private static Map<String, LignePrescription> indexerSansDoublon(Collection<LignePrescription> lignes) {
        Map<String, LignePrescription> index = new LinkedHashMap<>();
        for (LignePrescription ligne : Objects.requireNonNull(lignes, "lignes")) {
            String code = ligne.medicament().getCode();
            if (index.putIfAbsent(code, ligne) != null) {
                throw new RegleMetierException("Le médicament %s est prescrit plusieurs fois".formatted(code));
            }
        }
        return index;
    }

    private static LocalDateTime normaliser(LocalDateTime date) {
        return Objects.requireNonNull(date, "dateConsultation").truncatedTo(ChronoUnit.MINUTES);
    }

    private static void exigerDateFuture(LocalDateTime date, LocalDateTime maintenant) {
        if (!normaliser(date).isAfter(maintenant)) {
            throw new RegleMetierException(
                    "La date de consultation doit être postérieure à la date et à l'heure actuelles");
        }
    }

    private void exigerProgrammee(LocalDateTime maintenant, String operation) {
        if (!estProgrammee(maintenant)) {
            throw new ConflitException("La consultation n°%d a déjà eu lieu : elle ne peut plus être %s"
                    .formatted(numero, operation));
        }
    }

    /**
     * Retourne le numéro de la consultation ({@code null} tant qu'elle n'est pas persistée).
     *
     * @return le numéro de la consultation ({@code null} tant qu'elle n'est pas persistée)
     */
    public Long getNumero() {
        return numero;
    }

    /**
     * Retourne la date et l'heure de la consultation.
     *
     * @return la date et l'heure de la consultation
     */
    public LocalDateTime getDateConsultation() {
        return dateConsultation;
    }

    /**
     * Retourne le patient assistant à la consultation.
     *
     * @return le patient assistant à la consultation
     */
    public Patient getPatient() {
        return patient;
    }

    /**
     * Retourne le médecin donnant la consultation.
     *
     * @return le médecin donnant la consultation
     */
    public Medecin getMedecin() {
        return medecin;
    }

    /**
     * Retourne les prescriptions de la consultation, en lecture seule.
     *
     * @return les prescriptions de la consultation, en lecture seule
     */
    public List<Prescription> getPrescriptions() {
        return Collections.unmodifiableList(prescriptions);
    }
}
