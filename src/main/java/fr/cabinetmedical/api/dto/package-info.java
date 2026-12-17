/**
 * Objets de transfert de données (pattern DTO) échangés avec les clients de l'API.
 * <p>
 * Les entités JPA ne sont jamais exposées directement : les DTO, sous forme de {@code record}
 * immuables, découplent le contrat de l'API du modèle de persistance, évitent les problèmes de
 * chargement paresseux lors de la sérialisation et portent les contraintes de validation des
 * requêtes (suffixe {@code Request}).
 * </p>
 */
package fr.cabinetmedical.api.dto;
