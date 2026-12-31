package bg.tu_varna.sit.ticket_center.activity;

import bg.tu_varna.sit.ticket_center.activity.Activity.*;
import bg.tu_varna.sit.ticket_center.model.entity.DistributionRequest;
import bg.tu_varna.sit.ticket_center.model.entity.Event;
import bg.tu_varna.sit.ticket_center.model.enums.EventStatus;
import bg.tu_varna.sit.ticket_center.model.enums.NotificationType;
import bg.tu_varna.sit.ticket_center.model.enums.RequestStatus;
import bg.tu_varna.sit.ticket_center.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.time.format.DateTimeFormatter;

/** Превръща дейностите в известия в профилите на засегнатите потребители. */
@Component
@RequiredArgsConstructor
public class NotificationListener {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy 'г.' HH:mm");

    private final NotificationService notificationService;

    @EventListener
    public void on(RequestSent activity) {
        DistributionRequest request = activity.request();
        Event event = request.getEvent();
        notificationService.send(request.getDistributor(), NotificationType.NEW_REQUEST, event,
                "%s ви кани да продавате билети за „%s“ (%s, %s).".formatted(
                        event.getOrganizer().getCompanyName(), event.getTitle(), event.getCity(),
                        event.getStartsAt().format(DATE)));
    }

    @EventListener
    public void on(RequestAnswered activity) {
        DistributionRequest request = activity.request();
        boolean accepted = request.getStatus() == RequestStatus.ACCEPTED;
        notificationService.send(request.getEvent().getOrganizer(), NotificationType.REQUEST_ANSWERED,
                request.getEvent(), "%s %s заявката за „%s“.".formatted(request.getDistributor().getCompanyName(),
                        accepted ? "прие" : "отказа", request.getEvent().getTitle()));
    }

    @EventListener
    public void on(RequestWithdrawn activity) {
        DistributionRequest request = activity.request();
        notificationService.send(request.getDistributor(), NotificationType.REQUEST_WITHDRAWN, request.getEvent(),
                "Организаторът оттегли заявката за „%s“. Вече не можете да продавате билети за него."
                        .formatted(request.getEvent().getTitle()));
    }

    @EventListener
    public void on(EventUpdated activity) {
        Event event = activity.event();
        if (activity.notable()) {
            notifyDistributors(event, NotificationType.EVENT_CHANGED,
                    "Промяна в „%s“: %s, %s, %s.".formatted(event.getTitle(), event.getStartsAt().format(DATE),
                            event.getVenue(), event.getCity()));
        }
    }

    @EventListener
    public void on(EventClosed activity) {
        Event event = activity.event();
        if (event.getStatus() == EventStatus.CANCELLED) {
            notifyDistributors(event, NotificationType.EVENT_CANCELLED,
                    "Събитието „%s“ на %s е отменено. Продажбата на билети е спряна."
                            .formatted(event.getTitle(), event.getStartsAt().format(DATE)));
        }
    }

    @EventListener
    public void on(DistributorRated activity) {
        var rating = activity.rating();
        notificationService.send(rating.getDistributor(), NotificationType.RATING_RECEIVED, rating.getEvent(),
                "Получихте оценка %d от 5 за „%s“.".formatted(rating.getScore(), rating.getEvent().getTitle()));
    }

    private void notifyDistributors(Event event, NotificationType type, String message) {
        event.getRequests().stream()
                .filter(r -> r.getStatus() == RequestStatus.ACCEPTED || r.getStatus() == RequestStatus.PENDING)
                .forEach(r -> notificationService.send(r.getDistributor(), type, event, message));
    }
}
