package fr.cabinetmedical.api.entity;

/**
 * Rôles applicatifs des utilisateurs de l'API.
 * <p>
 * Spring Security applique la hiérarchie {@code ADMIN > MEDECIN > SECRETAIRE} :
 * chaque rôle hérite des droits des rôles qui lui sont inférieurs.
 * </p>
 */
public enum Role {

    /** Administrateur : tous les droits. */
    ADMIN,

    /** Médecin : accès aux données médicales (prescriptions, documents joints). */
    MEDECIN,

    /** Secrétaire : consultation des annuaires et gestion du planning des consultations. */
    SECRETAIRE
}
