package bg.tu_varna.sit.ticket_center.model.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum Role {
    ADMIN("Администратор"),
    ORGANIZER("Организатор"),
    DISTRIBUTOR("Разпространител");

    private final String label;
}
