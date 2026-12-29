package bg.tu_varna.sit.ticket_center.model.dto.response;

import bg.tu_varna.sit.ticket_center.model.enums.NotificationType;

import java.time.LocalDateTime;

public record NotificationResponse(Long id, NotificationType type, String message, Long eventId,
                                   LocalDateTime createdAt, boolean read) {
}
