package bg.tu_varna.sit.ticket_center;

import bg.tu_varna.sit.ticket_center.configuration.AppProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(AppProperties.class)
public class TicketCenterApplication {

    public static void main(String[] args) {
        SpringApplication.run(TicketCenterApplication.class, args);
    }
}
