package bg.tu_varna.sit.ticket_center.configuration;

import bg.tu_varna.sit.ticket_center.model.dto.request.SeatSelection;
import org.springframework.context.annotation.Configuration;
import org.springframework.format.FormatterRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Override
    public void addFormatters(FormatterRegistry registry) {
        registry.addConverter(String.class, SeatSelection.class, SeatSelection::parse);
    }
}
