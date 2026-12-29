package bg.tu_varna.sit.ticket_center.model.dto.response;

import java.math.BigDecimal;

public record TicketResponse(String code, String categoryName, Integer row, Integer seat, BigDecimal price) {
}
