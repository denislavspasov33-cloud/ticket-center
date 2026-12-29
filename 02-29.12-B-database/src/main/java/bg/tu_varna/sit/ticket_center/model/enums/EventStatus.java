package bg.tu_varna.sit.ticket_center.model.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum EventStatus {
    ACTIVE("В продажба"),
    COMPLETED("Приключило"),
    CANCELLED("Отменено");

    private final String label;
}
