package bg.tu_varna.sit.ticket_center.model.dto.response;

import bg.tu_varna.sit.ticket_center.model.enums.EventStatus;
import bg.tu_varna.sit.ticket_center.model.enums.EventType;

import java.time.LocalDateTime;

public record EventSummaryResponse(
        Long id,
        String title,
        EventType type,
        String city,
        String venue,
        LocalDateTime startsAt,
        EventStatus status,
        Long organizerId,
        String organizerName,
        int capacity,
        long sold) {

    public long free() {
        return capacity - sold;
    }

    public int soldPercent() {
        return capacity == 0 ? 0 : (int) Math.round(100.0 * sold / capacity);
    }
}
