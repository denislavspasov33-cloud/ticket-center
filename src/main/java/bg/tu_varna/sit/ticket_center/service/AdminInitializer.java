package bg.tu_varna.sit.ticket_center.service;

import bg.tu_varna.sit.ticket_center.configuration.AppProperties;
import bg.tu_varna.sit.ticket_center.model.entity.User;
import bg.tu_varna.sit.ticket_center.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.UUID;

/** При първо стартиране създава администратор, защото само той може да създава други профили. */
@Log4j2
@Component
@Order(1)
@RequiredArgsConstructor
public class AdminInitializer implements ApplicationRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AppProperties properties;
    private final Clock clock;

    @Override
    public void run(ApplicationArguments args) {
        if (userRepository.existsAdmin()) {
            return;
        }
        AppProperties.Admin config = properties.admin();
        String password = config.password();
        if (password == null || password.isBlank()) {
            password = UUID.randomUUID().toString();
            log.warn("Няма зададена ADMIN_PASSWORD. Временна парола на {}: {} - сменете я след вход.",
                    config.username(), password);
        }
        User admin = new User();
        admin.setUsername(config.username().toLowerCase(Locale.ROOT));
        admin.setPasswordHash(passwordEncoder.encode(password));
        admin.setFullName("Администратор");
        admin.setEmail(config.email());
        admin.setCreatedAt(LocalDateTime.now(clock));
        userRepository.save(admin);
        log.info("Създаден е администратор {}", admin.getUsername());
    }
}
