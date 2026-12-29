package bg.tu_varna.sit.ticket_center.model.dto.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record SaleSummaryResponse(Long id, LocalDateTime soldAt, Long eventId, String eventTitle,
                                  String distributorName, String buyerName, String buyerEmail,
                                  long tickets, BigDecimal totalAmount) {
}
