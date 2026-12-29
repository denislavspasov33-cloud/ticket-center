package bg.tu_varna.sit.ticket_center.model.dto.response;

import org.springframework.http.HttpStatus;

import java.time.Instant;
import java.util.Map;

/** Единен формат на грешките в REST API. */
public record ErrorDetail(Instant timestamp, int status, String message, Map<String, String> fieldErrors) {

    public static ErrorDetail of(HttpStatus status, String message) {
        return new ErrorDetail(Instant.now(), status.value(), message, Map.of());
    }

    public static ErrorDetail of(HttpStatus status, String message, Map<String, String> fieldErrors) {
        return new ErrorDetail(Instant.now(), status.value(), message, fieldErrors);
    }
}
