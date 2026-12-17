package fr.cabinetmedical.api.exception;

import java.io.Serial;

/**
 * Levée lorsqu'un fichier envoyé est inexploitable (vide, sans nom, illisible…).
 * <p>Traduite en réponse HTTP {@code 400 Bad Request}.</p>
 */
public class FichierInvalideException extends RuntimeException {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * Crée l'exception.
     *
     * @param message description du problème
     */
    public FichierInvalideException(String message) {
        super(message);
    }

    /**
     * Crée l'exception avec sa cause.
     *
     * @param message description du problème
     * @param cause   erreur d'origine
     */
    public FichierInvalideException(String message, Throwable cause) {
        super(message, cause);
    }
}
