package bg.tu_varna.sit.ticket_center.model.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum RequestStatus {
    PENDING("Чака отговор"),
    ACCEPTED("Приета"),
    DECLINED("Отказана"),
    WITHDRAWN("Оттеглена");

    private final String label;
}
