package fr.cabinetmedical.api.exception;

import java.io.Serial;

/**
 * Levée lorsqu'une opération est incompatible avec l'état actuel d'une ressource
 * (modification d'une consultation déjà passée, créneau du médecin déjà occupé…).
 * <p>Traduite en réponse HTTP {@code 409 Conflict}.</p>
 */
public class ConflitException extends RuntimeException {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * Crée l'exception.
     *
     * @param message description du conflit
     */
    public ConflitException(String message) {
        super(message);
    }
}
