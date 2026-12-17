package fr.cabinetmedical.api.service;

import fr.cabinetmedical.api.dto.DocumentDto;

import java.util.List;

/**
 * Gestion des documents (fichiers) joints aux consultations.
 */
public interface DocumentService {

    /**
     * Joint un fichier à une consultation.
     *
     * @param numeroConsultation numéro de la consultation
     * @param fichier            fichier reçu
     * @return les métadonnées du document créé
     * @throws fr.cabinetmedical.api.exception.RessourceIntrouvableException   si la consultation n'existe pas
     * @throws fr.cabinetmedical.api.exception.FichierInvalideException        si le fichier est vide ou sans nom
     * @throws fr.cabinetmedical.api.exception.TypeFichierNonSupporteException si son type n'est pas autorisé
     */
    DocumentDto joindre(Long numeroConsultation, FichierEntrant fichier);

    /**
     * Liste les documents joints à une consultation.
     *
     * @param numeroConsultation numéro de la consultation
     * @return les métadonnées des documents, du plus ancien au plus récent
     * @throws fr.cabinetmedical.api.exception.RessourceIntrouvableException si la consultation n'existe pas
     */
    List<DocumentDto> lister(Long numeroConsultation);

    /**
     * Prépare le téléchargement d'un document.
     *
     * @param numeroConsultation numéro de la consultation
     * @param idDocument         identifiant du document
     * @return le contenu et ses métadonnées
     * @throws fr.cabinetmedical.api.exception.RessourceIntrouvableException si le document n'existe pas
     *                                                                       pour cette consultation
     */
    DocumentTelechargement telecharger(Long numeroConsultation, Long idDocument);

    /**
     * Supprime un document joint.
     *
     * @param numeroConsultation numéro de la consultation
     * @param idDocument         identifiant du document
     * @throws fr.cabinetmedical.api.exception.RessourceIntrouvableException si le document n'existe pas
     *                                                                       pour cette consultation
     */
    void supprimer(Long numeroConsultation, Long idDocument);
}
