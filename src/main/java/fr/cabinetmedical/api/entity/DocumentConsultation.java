package fr.cabinetmedical.api.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Document (fichier) joint à une consultation : compte rendu, résultat d'analyse, ordonnance scannée…
 * <p>
 * Le document et son contenu sont stockés en base de données. Le contenu binaire est placé dans
 * une table à part ({@link ContenuDocument}), chargée à la demande : lister les documents d'une
 * consultation ne lit que leurs informations (nom, type, taille, date).
 * </p>
 */
@Entity
@Table(name = "document_consultation")
public class DocumentConsultation {

    /** Identifiant technique du document. */
    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "document_seq")
    @SequenceGenerator(name = "document_seq", sequenceName = "document_consultation_seq", allocationSize = 1)
    @Column(name = "id_document")
    private Long id;

    /** Consultation à laquelle le document est joint. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "numero", nullable = false)
    private Consultation consultation;

    /** Nom du fichier tel que fourni par le client (assaini). */
    @Column(name = "nom_fichier", nullable = false, length = 255)
    private String nomFichier;

    /** Type MIME du contenu. */
    @Column(name = "type_contenu", nullable = false, length = 100)
    private String typeContenu;

    /** Taille du contenu en octets. */
    @Column(name = "taille_octets", nullable = false)
    private long taille;

    /** Contenu binaire du fichier, enregistré et supprimé avec le document, chargé seulement à la demande. */
    @OneToOne(fetch = FetchType.LAZY, optional = false, cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "id_contenu", nullable = false, unique = true)
    private ContenuDocument contenu;

    /** Date et heure d'ajout du document. */
    @Column(name = "date_ajout", nullable = false)
    private LocalDateTime dateAjout;

    /** Constructeur réservé à JPA. */
    protected DocumentConsultation() {
    }

    /**
     * Crée un document joint avec son contenu ; la taille est celle du contenu.
     *
     * @param consultation consultation concernée
     * @param nomFichier   nom du fichier
     * @param typeContenu  type MIME
     * @param donnees      octets du fichier
     * @param dateAjout    date et heure d'ajout
     */
    public DocumentConsultation(Consultation consultation, String nomFichier, String typeContenu, byte[] donnees,
                                LocalDateTime dateAjout) {
        this.consultation = Objects.requireNonNull(consultation, "consultation");
        this.nomFichier = Objects.requireNonNull(nomFichier, "nomFichier");
        this.typeContenu = Objects.requireNonNull(typeContenu, "typeContenu");
        this.contenu = new ContenuDocument(donnees);
        this.taille = donnees.length;
        this.dateAjout = Objects.requireNonNull(dateAjout, "dateAjout");
    }

    /**
     * Retourne l'identifiant du document.
     *
     * @return l'identifiant du document
     */
    public Long getId() {
        return id;
    }

    /**
     * Retourne la consultation à laquelle le document est joint.
     *
     * @return la consultation à laquelle le document est joint
     */
    public Consultation getConsultation() {
        return consultation;
    }

    /**
     * Retourne le nom du fichier.
     *
     * @return le nom du fichier
     */
    public String getNomFichier() {
        return nomFichier;
    }

    /**
     * Retourne le type MIME du contenu.
     *
     * @return le type MIME du contenu
     */
    public String getTypeContenu() {
        return typeContenu;
    }

    /**
     * Retourne la taille du contenu en octets.
     *
     * @return la taille du contenu en octets
     */
    public long getTaille() {
        return taille;
    }

    /**
     * Retourne une copie des octets du fichier (lus en base à ce moment-là).
     *
     * @return une copie des octets du fichier
     */
    public byte[] getContenu() {
        return contenu.getDonnees();
    }

    /**
     * Retourne la date et l'heure d'ajout.
     *
     * @return la date et l'heure d'ajout
     */
    public LocalDateTime getDateAjout() {
        return dateAjout;
    }
}
