package bg.tu_varna.sit.ticket_center.configuration;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.ZoneId;

@ConfigurationProperties("app")
public record AppProperties(
        ZoneId zone,
        Admin admin,
        Notifications notifications,
        Forecast forecast) {

    public record Admin(String username, String password, String email) {
    }

    public record Notifications(int unsoldDaysBefore, int unsoldRepeatHours) {
    }

    public record Forecast(int minCompletedEvents) {
    }
}
