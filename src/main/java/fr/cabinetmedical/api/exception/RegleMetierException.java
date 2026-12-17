package fr.cabinetmedical.api.exception;

import java.io.Serial;

/**
 * Levée lorsqu'une requête, bien formée, viole une règle métier
 * (date de consultation passée, médicament prescrit deux fois…).
 * <p>Traduite en réponse HTTP {@code 422 Unprocessable Entity}.</p>
 */
public class RegleMetierException extends RuntimeException {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * Crée l'exception.
     *
     * @param message description de la règle non respectée
     */
    public RegleMetierException(String message) {
        super(message);
    }
}
