package fr.cabinetmedical.api;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * Point d'entrée de l'API REST du cabinet médical.
 * <p>
 * L'application expose des services REST sécurisés par jeton JWT permettant de consulter
 * les patients et les médecins, de gérer le planning des consultations, les prescriptions
 * de médicaments et les documents joints aux consultations.
 * </p>
 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class CabinetMedicalApplication {

    /**
     * Démarre l'application Spring Boot.
     *
     * @param args arguments de la ligne de commande
     */
    public static void main(String[] args) {
        SpringApplication.run(CabinetMedicalApplication.class, args);
    }
}
