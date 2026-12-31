package bg.tu_varna.sit.ticket_center.service;

import bg.tu_varna.sit.ticket_center.component.Formatter;
import bg.tu_varna.sit.ticket_center.configuration.AppProperties;
import bg.tu_varna.sit.ticket_center.model.entity.DistributionRequest;
import bg.tu_varna.sit.ticket_center.model.entity.Event;
import bg.tu_varna.sit.ticket_center.model.entity.User;
import bg.tu_varna.sit.ticket_center.model.enums.EventStatus;
import bg.tu_varna.sit.ticket_center.model.enums.NotificationType;
import bg.tu_varna.sit.ticket_center.model.enums.RequestStatus;
import bg.tu_varna.sit.ticket_center.repository.EventRepository;
import bg.tu_varna.sit.ticket_center.repository.NotificationRepository;
import bg.tu_varna.sit.ticket_center.repository.SalesStatisticsDao;
import bg.tu_varna.sit.ticket_center.repository.SalesStatisticsDao.EventSales;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Периодичните известия: обобщение на продажбите и наближаващи събития с непродадени билети. */
@Service
@RequiredArgsConstructor
@Transactional
public class ReminderService {

    private final EventRepository eventRepository;
    private final NotificationRepository notificationRepository;
    private final SalesStatisticsDao statisticsDao;
    private final NotificationService notificationService;
    private final AppProperties properties;
    private final Clock clock;
    private final Formatter formatter;

    /** Съобщава на организатора колко билета са продадени от предишното обобщение насам. */
    public int sendSalesSummaries() {
        int sent = 0;
        List<Event> events = eventRepository.findAllByStatus(EventStatus.ACTIVE);
        Map<Long, EventSales> totals = statisticsDao.salesByEvent(events.stream().map(Event::getId).toList(), null);
        for (Event event : events) {
            LocalDateTime since = notificationRepository
                    .lastSentAt(event.getId(), NotificationType.SALES_SUMMARY).orElse(event.getCreatedAt());
            long fresh = statisticsDao.ticketsSoldSince(event.getId(), since);
            if (fresh > 0) {
                EventSales total = totals.get(event.getId());
                notificationService.send(event.getOrganizer(), NotificationType.SALES_SUMMARY, event,
                        "„%s“: нови продажби за %s. Общо %d от %d места, приход %s.".formatted(event.getTitle(),
                                formatter.tickets(fresh), total.tickets(), event.getCapacity(),
                                formatter.money(total.revenue())));
                sent++;
            }
        }
        return sent;
    }

    /** Предупреждава собственика и разпространителите, но не по-често от зададения интервал. */
    public int sendUnsoldWarnings() {
        LocalDateTime now = LocalDateTime.now(clock);
        LocalDateTime repeatAfter = now.minusHours(properties.notifications().unsoldRepeatHours());
        List<Event> events = eventRepository.findAllByStatusAndStartsAtBetween(EventStatus.ACTIVE, now,
                now.plusDays(properties.notifications().unsoldDaysBefore()));
        Map<Long, EventSales> sales = statisticsDao.salesByEvent(events.stream().map(Event::getId).toList(), null);
        int sent = 0;
        for (Event event : events) {
            long unsold = event.getCapacity() - sales.getOrDefault(event.getId(), EventSales.NONE).tickets();
            if (unsold == 0) {
                continue;
            }
            String message = "„%s“ започва %s, а непродадени са %d от %d билета.".formatted(
                    event.getTitle(), when(now, event.getStartsAt()), unsold, event.getCapacity());
            for (User recipient : recipients(event)) {
                if (!notificationRepository.existsByRecipientIdAndEventIdAndTypeAndCreatedAtAfter(
                        recipient.getId(), event.getId(), NotificationType.UPCOMING_UNSOLD, repeatAfter)) {
                    notificationService.send(recipient, NotificationType.UPCOMING_UNSOLD, event, message);
                    sent++;
                }
            }
        }
        return sent;
    }

    private List<User> recipients(Event event) {
        List<User> recipients = new ArrayList<>();
        recipients.add(event.getOrganizer());
        event.getRequests().stream()
                .filter(r -> r.getStatus() == RequestStatus.ACCEPTED)
                .map(DistributionRequest::getDistributor)
                .forEach(recipients::add);
        return recipients;
    }

    private String when(LocalDateTime now, LocalDateTime start) {
        long days = ChronoUnit.DAYS.between(now.toLocalDate(), start.toLocalDate());
        return days == 0 ? "днес" : days == 1 ? "утре" : "след " + days + " дни";
    }
}
