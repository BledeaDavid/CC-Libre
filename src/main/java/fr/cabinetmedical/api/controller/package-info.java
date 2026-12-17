/**
 * Contrôleurs REST : couche de présentation de l'API.
 * <p>
 * Les contrôleurs se limitent au protocole HTTP (routes, validation des entrées, codes de statut,
 * en-têtes) et délèguent tout traitement aux services. Les autorisations par rôle sont déclarées
 * par {@code @PreAuthorize} ; la documentation OpenAPI par les annotations {@code @Operation}.
 * </p>
 */
package fr.cabinetmedical.api.controller;
