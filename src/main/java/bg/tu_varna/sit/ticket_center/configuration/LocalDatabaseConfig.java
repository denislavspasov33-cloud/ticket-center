package bg.tu_varna.sit.ticket_center.configuration;

import com.zaxxer.hikari.HikariDataSource;
import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import javax.sql.DataSource;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.DriverManager;
import java.sql.SQLException;

/** Профил local: стартира вградена PostgreSQL, за да работи проектът без инсталирана база. */
@Log4j2
@Configuration
@Profile("local")
public class LocalDatabaseConfig {

    @Bean
    public DataSource dataSource(@Value("${app.local-db.directory}") Path directory,
                                 @Value("${app.local-db.port}") int port) throws IOException {
        String url = "jdbc:postgresql://localhost:%d/postgres".formatted(port);
        // Ако приложението е било спряно принудително, сървърът още работи и се използва повторно.
        if (!isRunning(url)) {
            Files.createDirectories(directory.toAbsolutePath().getParent());
            EmbeddedPostgres.builder()
                    .setDataDirectory(directory.toAbsolutePath())
                    .setCleanDataDirectory(false)
                    .setPort(port)
                    .start();
        }
        log.info("Локална PostgreSQL на порт {}, данни в {}", port, directory.toAbsolutePath());
        HikariDataSource dataSource = new HikariDataSource();
        dataSource.setJdbcUrl(url);
        dataSource.setUsername("postgres");
        return dataSource;
    }

    private boolean isRunning(String url) {
        try (var ignored = DriverManager.getConnection(url, "postgres", null)) {
            return true;
        } catch (SQLException e) {
            return false;
        }
    }
}
