package bg.tu_varna.sit.ticket_center.service;

import bg.tu_varna.sit.ticket_center.ai.SalesForecastService;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Задачи по график; часовете са в application.properties. */
@Log4j2
@Component
@RequiredArgsConstructor
public class ScheduledJobs {

    private final EventService eventService;
    private final ReminderService reminderService;
    private final SalesForecastService forecastService;

    @Scheduled(cron = "${app.scheduling.complete-events}", zone = "${app.zone}")
    public void completePastEvents() {
        log.info("Приключени събития: {}", eventService.completePastEvents());
    }

    @Scheduled(cron = "${app.scheduling.sales-summary}", zone = "${app.zone}")
    public void sendSalesSummaries() {
        log.info("Изпратени обобщения за продажби: {}", reminderService.sendSalesSummaries());
    }

    @Scheduled(cron = "${app.scheduling.unsold-warning}", zone = "${app.zone}")
    public void sendUnsoldWarnings() {
        log.info("Изпратени предупреждения за непродадени билети: {}", reminderService.sendUnsoldWarnings());
    }

    @Scheduled(cron = "${app.scheduling.train-forecast}", zone = "${app.zone}")
    public void trainForecast() {
        forecastService.train();
    }
}
