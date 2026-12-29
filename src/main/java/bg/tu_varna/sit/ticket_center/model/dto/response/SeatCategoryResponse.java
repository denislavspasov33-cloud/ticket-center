package bg.tu_varna.sit.ticket_center.model.dto.response;

import java.math.BigDecimal;

public record SeatCategoryResponse(Long id, String name, BigDecimal price, boolean seated,
                                   Integer rowCount, Integer seatsPerRow, int capacity, long sold) {

    public long free() {
        return capacity - sold;
    }
}
