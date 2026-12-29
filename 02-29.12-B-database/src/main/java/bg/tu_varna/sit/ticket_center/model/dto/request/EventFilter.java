package bg.tu_varna.sit.ticket_center.model.dto.request;

import bg.tu_varna.sit.ticket_center.model.enums.EventStatus;
import bg.tu_varna.sit.ticket_center.model.enums.EventType;

public record EventFilter(String text, EventType type, EventStatus status) {
}
