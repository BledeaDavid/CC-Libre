package fr.cabinetmedical.api.exception;

import java.io.Serial;

/**
 * Levée lorsqu'une ressource demandée (patient, médecin, consultation…) n'existe pas.
 * <p>Traduite en réponse HTTP {@code 404 Not Found}.</p>
 */
public class RessourceIntrouvableException extends RuntimeException {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * Crée l'exception avec un message explicite.
     *
     * @param message description de la ressource manquante
     */
    public RessourceIntrouvableException(String message) {
        super(message);
    }

    /**
     * Crée l'exception pour une ressource identifiée, avec un message de la forme
     * « Patient introuvable : 185057512345623 ».
     *
     * @param ressource   libellé de la ressource recherchée
     * @param identifiant identifiant recherché
     */
    public RessourceIntrouvableException(String ressource, Object identifiant) {
        this("%s introuvable : %s".formatted(ressource, identifiant));
    }
}
