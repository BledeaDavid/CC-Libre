/**
 * Sécurité de l'API (Spring Security).
 * <ul>
 *   <li><b>Authentification</b> : {@code POST /api/auth/login} vérifie le couple login / mot de passe
 *       (comptes en base, mots de passe hachés BCrypt) et délivre un jeton JWT signé (HMAC-SHA256) ;</li>
 *   <li><b>Contrôle du jeton</b> : chaque requête porte l'en-tête {@code Authorization: Bearer <jeton>},
 *       validé par le support « resource server » de Spring Security (signature, expiration, émetteur) ;</li>
 *   <li><b>Autorisations</b> : rôles {@code ADMIN > MEDECIN > SECRETAIRE} (hiérarchie), contrôlés par
 *       {@code @PreAuthorize} sur les contrôleurs ;</li>
 *   <li><b>Configuration</b> : API sans état (pas de session), CORS paramétrable, CSRF désactivé car
 *       aucun cookie d'authentification n'est utilisé, erreurs 401 / 403 au format Problem Details.</li>
 * </ul>
 */
package fr.cabinetmedical.api.security;
