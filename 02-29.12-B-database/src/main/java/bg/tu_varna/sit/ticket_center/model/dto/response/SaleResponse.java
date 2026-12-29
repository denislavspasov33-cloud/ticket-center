package bg.tu_varna.sit.ticket_center.model.dto.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record SaleResponse(
        Long id,
        LocalDateTime soldAt,
        Long eventId,
        String eventTitle,
        LocalDateTime eventStartsAt,
        String eventCity,
        String eventVenue,
        String distributorName,
        String buyerName,
        String buyerEmail,
        String buyerPhone,
        BigDecimal totalAmount,
        BigDecimal honorariumAmount,
        List<TicketResponse> tickets) {
}
