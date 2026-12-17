package fr.cabinetmedical.api.exception;

import java.io.Serial;

/**
 * Levée lorsque le type d'un fichier joint ne fait pas partie des types autorisés.
 * <p>Traduite en réponse HTTP {@code 415 Unsupported Media Type}.</p>
 */
public class TypeFichierNonSupporteException extends RuntimeException {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * Crée l'exception.
     *
     * @param message description du type refusé
     */
    public TypeFichierNonSupporteException(String message) {
        super(message);
    }
}
