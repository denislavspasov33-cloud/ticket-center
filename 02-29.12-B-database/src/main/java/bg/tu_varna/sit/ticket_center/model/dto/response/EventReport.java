package bg.tu_varna.sit.ticket_center.model.dto.response;

import bg.tu_varna.sit.ticket_center.model.enums.EventStatus;
import bg.tu_varna.sit.ticket_center.model.enums.EventType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** Справка за събитията с начална дата в избрания период. Сумите не включват отменените. */
public record EventReport(LocalDate from, LocalDate to, List<Row> rows, Totals totals) {

    public record Row(
            Long eventId,
            LocalDateTime startsAt,
            String title,
            EventType type,
            String city,
            String venue,
            EventStatus status,
            String organizerName,
            int capacity,
            long sold,
            BigDecimal revenue,
            BigDecimal distributorHonorarium,
            BigDecimal organizerHonorarium) {

        public int soldPercent() {
            return capacity == 0 ? 0 : (int) Math.round(100.0 * sold / capacity);
        }
    }

    public record Totals(long events, long capacity, long sold, BigDecimal revenue,
                         BigDecimal distributorHonorarium, BigDecimal organizerHonorarium) {
    }
}
