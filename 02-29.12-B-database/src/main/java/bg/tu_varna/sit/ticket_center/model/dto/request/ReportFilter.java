package bg.tu_varna.sit.ticket_center.model.dto.request;

import bg.tu_varna.sit.ticket_center.model.enums.EventStatus;
import bg.tu_varna.sit.ticket_center.model.enums.EventType;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

/** Период (включително двете дати) и незадължителни филтри. */
public record ReportFilter(
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
        EventType type,
        EventStatus status,
        Long distributorId) {
}
