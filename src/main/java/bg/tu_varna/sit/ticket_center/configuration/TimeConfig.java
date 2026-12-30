package bg.tu_varna.sit.ticket_center.configuration;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.time.Clock;

@Configuration
public class TimeConfig {

    /** Общ часовник за услугите; в тестовете се заменя с фиксиран. */
    @Bean
    public Clock clock(AppProperties properties) {
        return Clock.system(properties.zone());
    }

    @Configuration
    @EnableScheduling
    @ConditionalOnProperty(name = "app.scheduling.enabled", havingValue = "true")
    static class SchedulingConfig {
    }
}
