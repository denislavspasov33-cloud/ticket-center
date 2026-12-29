package bg.tu_varna.sit.ticket_center.model.dto.response;

import bg.tu_varna.sit.ticket_center.model.enums.EventType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Справка за продажбите на разпространителите в избрания период, по видове събития. */
public record DistributorReport(LocalDate from, LocalDate to, List<Section> sections) {

    public record Section(ClientResponse distributor, List<Row> rows) {

        public long tickets() {
            return rows.stream().mapToLong(Row::tickets).sum();
        }

        public BigDecimal revenue() {
            return rows.stream().map(Row::revenue).reduce(BigDecimal.ZERO, BigDecimal::add);
        }

        public BigDecimal honorarium() {
            return rows.stream().map(Row::honorarium).reduce(BigDecimal.ZERO, BigDecimal::add);
        }
    }

    public record Row(EventType type, long events, long tickets, BigDecimal revenue, BigDecimal honorarium) {
    }
}
