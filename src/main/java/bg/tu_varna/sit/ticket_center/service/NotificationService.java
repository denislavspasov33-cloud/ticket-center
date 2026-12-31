package bg.tu_varna.sit.ticket_center.service;

import bg.tu_varna.sit.ticket_center.component.AppUserPrincipal;
import bg.tu_varna.sit.ticket_center.model.dto.response.NotificationResponse;
import bg.tu_varna.sit.ticket_center.model.dto.response.PageResponse;
import bg.tu_varna.sit.ticket_center.model.entity.Event;
import bg.tu_varna.sit.ticket_center.model.entity.User;
import bg.tu_varna.sit.ticket_center.model.enums.NotificationType;

public interface NotificationService {

    void send(User recipient, NotificationType type, Event event, String message);

    PageResponse<NotificationResponse> findMine(AppUserPrincipal actor, int page);

    long countUnread(AppUserPrincipal actor);

    /** Отбелязва известието като прочетено и връща id на събитието му (или null). */
    Long markRead(Long id, AppUserPrincipal actor);

    void markAllRead(AppUserPrincipal actor);
}
