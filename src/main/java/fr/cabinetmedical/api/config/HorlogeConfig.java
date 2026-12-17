package fr.cabinetmedical.api.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

/**
 * Fournit l'horloge de l'application.
 * <p>
 * Injecter un {@link Clock} plutôt qu'appeler directement {@code LocalDateTime.now()} rend les
 * règles temporelles (consultation programmée ou passée, date d'émission des jetons) testables
 * de manière déterministe avec une horloge fixe.
 * </p>
 */
@Configuration(proxyBeanMethods = false)
public class HorlogeConfig {

    /**
     * Horloge système, dans le fuseau horaire par défaut de la machine.
     *
     * @return l'horloge de l'application
     */
    @Bean
    public Clock horloge() {
        return Clock.systemDefaultZone();
    }
}
