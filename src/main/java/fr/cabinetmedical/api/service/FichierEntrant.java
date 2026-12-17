package fr.cabinetmedical.api.service;

import org.springframework.core.io.InputStreamSource;

/**
 * Fichier reçu par l'API, indépendant de la couche web : le contrôleur adapte le
 * {@code MultipartFile} de Spring MVC vers cet objet, ce qui garde les services testables
 * sans requête HTTP.
 *
 * @param nomOriginal nom du fichier fourni par le client
 * @param typeContenu type MIME déclaré par le client
 * @param taille      taille en octets
 * @param contenu     source du contenu binaire
 */
public record FichierEntrant(String nomOriginal, String typeContenu, long taille, InputStreamSource contenu) {
}
