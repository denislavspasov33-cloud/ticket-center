package bg.tu_varna.sit.ticket_center.model.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum NotificationType {
    NEW_REQUEST("Нова заявка"),
    REQUEST_ANSWERED("Отговор на заявка"),
    REQUEST_WITHDRAWN("Оттеглена заявка"),
    SALES_SUMMARY("Продадени билети"),
    UPCOMING_UNSOLD("Непродадени билети"),
    EVENT_CHANGED("Промяна в събитие"),
    EVENT_CANCELLED("Отменено събитие"),
    RATING_RECEIVED("Нова оценка");

    private final String label;
}
