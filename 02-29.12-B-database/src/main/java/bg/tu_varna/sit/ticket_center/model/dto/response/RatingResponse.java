package bg.tu_varna.sit.ticket_center.model.dto.response;

import java.time.LocalDateTime;

public record RatingResponse(Long eventId, String eventTitle, String organizerName,
                             int score, String comment, LocalDateTime createdAt) {
}
