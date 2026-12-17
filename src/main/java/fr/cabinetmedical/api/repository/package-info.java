/**
 * Couche d'accès aux données : interfaces Spring Data JPA.
 * <p>
 * Les requêtes sont dérivées des noms de méthodes (ce qui échappe automatiquement les caractères
 * spéciaux des recherches {@code LIKE}) et les associations nécessaires sont chargées par
 * {@link org.springframework.data.jpa.repository.EntityGraph} afin d'éviter le problème des
 * requêtes N+1.
 * </p>
 */
package fr.cabinetmedical.api.repository;
