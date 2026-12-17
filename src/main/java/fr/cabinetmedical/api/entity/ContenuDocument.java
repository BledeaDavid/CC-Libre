package fr.cabinetmedical.api.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;
import org.hibernate.Length;

import java.util.Objects;

/**
 * Contenu binaire d'un document joint, stocké en base de données.
 * <p>
 * Il est séparé des informations du document ({@link DocumentConsultation}) dans sa propre table :
 * lister les documents d'une consultation ne charge ainsi jamais les fichiers eux-mêmes, seulement
 * leur nom, type et taille. Son cycle de vie suit celui du document.
 * </p>
 */
@Entity
@Table(name = "contenu_document")
public class ContenuDocument {

    /** Identifiant technique du contenu. */
    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "contenu_document_seq")
    @SequenceGenerator(name = "contenu_document_seq", sequenceName = "contenu_document_seq", allocationSize = 1)
    @Column(name = "id_contenu")
    private Long id;

    /**
     * Octets du fichier. La longueur maximale explicite donne un {@code LONGBLOB} sous MariaDB
     * (sans elle, Hibernate crée un {@code TINYBLOB} limité à 255 octets) et un {@code BLOB} sous Oracle ;
     * la taille réelle des fichiers est limitée par {@code spring.servlet.multipart.max-file-size}.
     */
    @Lob
    @Column(name = "donnees", nullable = false, length = Length.LONG32)
    private byte[] donnees;

    /** Constructeur réservé à JPA. */
    protected ContenuDocument() {
    }

    /**
     * Crée le contenu d'un document ; réservé au document (voir {@link DocumentConsultation}).
     *
     * @param donnees octets du fichier (copiés)
     */
    ContenuDocument(byte[] donnees) {
        this.donnees = Objects.requireNonNull(donnees, "donnees").clone();
    }

    /**
     * Retourne une copie des octets du fichier.
     *
     * @return une copie des octets du fichier
     */
    byte[] getDonnees() {
        return donnees.clone();
    }
}
