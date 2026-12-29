package bg.tu_varna.sit.ticket_center.model.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum EventType {
    CONCERT("Концерт"),
    THEATRE("Театър"),
    FESTIVAL("Фестивал"),
    SPORT("Спорт"),
    CONFERENCE("Конференция"),
    CINEMA("Кино"),
    OTHER("Друго");

    private final String label;
}
