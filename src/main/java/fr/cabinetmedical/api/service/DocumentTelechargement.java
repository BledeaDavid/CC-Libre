package fr.cabinetmedical.api.service;

import org.springframework.core.io.Resource;

/**
 * Document prêt à être téléchargé : contenu et informations nécessaires aux en-têtes HTTP.
 *
 * @param nomFichier  nom du fichier
 * @param typeContenu type MIME
 * @param taille      taille en octets
 * @param contenu     contenu binaire
 */
public record DocumentTelechargement(String nomFichier, String typeContenu, long taille, Resource contenu) {
}
