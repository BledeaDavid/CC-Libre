package fr.cabinetmedical.api.service;

import fr.cabinetmedical.api.dto.PrescriptionDto;
import fr.cabinetmedical.api.dto.PrescriptionRequest;

import java.util.List;

/**
 * Gestion des médicaments prescrits lors des consultations.
 */
public interface PrescriptionService {

    /**
     * Détaille les médicaments prescrits dans une consultation, triés par code.
     *
     * @param numeroConsultation numéro de la consultation
     * @return les médicaments prescrits et leur nombre de prises
     * @throws fr.cabinetmedical.api.exception.RessourceIntrouvableException si la consultation n'existe pas
     */
    List<PrescriptionDto> lister(Long numeroConsultation);

    /**
     * Crée la prescription d'une consultation qui n'en a pas encore.
     *
     * @param numeroConsultation numéro de la consultation
     * @param requete            médicaments prescrits (au moins un)
     * @return la prescription créée, triée par code
     * @throws fr.cabinetmedical.api.exception.RessourceIntrouvableException si la consultation ou un médicament
     *                                                                       n'existe pas
     * @throws fr.cabinetmedical.api.exception.ConflitException              si la consultation a déjà une
     *                                                                       prescription
     * @throws fr.cabinetmedical.api.exception.RegleMetierException          si la liste est vide ou si un
     *                                                                       médicament est en double
     */
    List<PrescriptionDto> creer(Long numeroConsultation, PrescriptionRequest requete);

    /**
     * Modifie la prescription existante d'une consultation : la liste fournie remplace la précédente.
     *
     * @param numeroConsultation numéro de la consultation
     * @param requete            nouvelle liste de médicaments (vide : la prescription est supprimée)
     * @return la prescription résultante, triée par code
     * @throws fr.cabinetmedical.api.exception.RessourceIntrouvableException si la consultation, sa prescription
     *                                                                       ou un médicament n'existe pas
     * @throws fr.cabinetmedical.api.exception.RegleMetierException          si un médicament est en double
     */
    List<PrescriptionDto> modifier(Long numeroConsultation, PrescriptionRequest requete);
}
