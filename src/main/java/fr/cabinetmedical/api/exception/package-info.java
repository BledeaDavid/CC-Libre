/**
 * Exceptions applicatives et gestion globale des erreurs.
 * <p>
 * Les couches métier lèvent des exceptions explicites
 * ({@link fr.cabinetmedical.api.exception.RessourceIntrouvableException},
 * {@link fr.cabinetmedical.api.exception.RegleMetierException},
 * {@link fr.cabinetmedical.api.exception.ConflitException}…), indépendantes du protocole HTTP.
 * Leur traduction en réponses HTTP au format <em>Problem Details</em> (RFC 9457) est centralisée
 * dans {@link fr.cabinetmedical.api.exception.GestionnaireExceptions}.
 * </p>
 */
package fr.cabinetmedical.api.exception;
