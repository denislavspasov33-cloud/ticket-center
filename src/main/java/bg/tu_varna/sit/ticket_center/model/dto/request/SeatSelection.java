package bg.tu_varna.sit.ticket_center.model.dto.request;

import jakarta.validation.constraints.NotNull;

/** Избрано номерирано място. В уеб формата се подава като текст „вид:ред:място“. */
public record SeatSelection(@NotNull Long categoryId, @NotNull Integer row, @NotNull Integer seat) {

    public static SeatSelection parse(String text) {
        String[] parts = text.split(":");
        if (parts.length != 3) {
            throw new IllegalArgumentException("Невалидно място: " + text);
        }
        return new SeatSelection(Long.valueOf(parts[0]), Integer.valueOf(parts[1]), Integer.valueOf(parts[2]));
    }
}
