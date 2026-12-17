/**
 * Conversion des entités JPA en DTO.
 * <p>
 * Chaque convertisseur implémente l'interface générique
 * {@link fr.cabinetmedical.api.mapper.DtoMapper} ; ils sont injectés dans les services
 * (responsabilité unique : la conversion est isolée de la logique métier).
 * </p>
 */
package fr.cabinetmedical.api.mapper;
