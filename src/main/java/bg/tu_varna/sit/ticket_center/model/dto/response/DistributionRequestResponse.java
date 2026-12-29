package bg.tu_varna.sit.ticket_center.model.dto.response;

import bg.tu_varna.sit.ticket_center.model.enums.EventStatus;
import bg.tu_varna.sit.ticket_center.model.enums.EventType;
import bg.tu_varna.sit.ticket_center.model.enums.RequestStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record DistributionRequestResponse(
        Long id,
        Long eventId,
        String eventTitle,
        EventType eventType,
        String eventCity,
        LocalDateTime eventStartsAt,
        EventStatus eventStatus,
        String organizerName,
        Long distributorId,
        String distributorName,
        RequestStatus status,
        BigDecimal honorariumPercent,
        LocalDateTime createdAt,
        LocalDateTime respondedAt) {
}
