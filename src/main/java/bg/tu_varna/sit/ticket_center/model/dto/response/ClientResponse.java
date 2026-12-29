package bg.tu_varna.sit.ticket_center.model.dto.response;

import bg.tu_varna.sit.ticket_center.model.enums.Role;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Организатор или разпространител. Рейтингът е попълнен само за разпространители. */
public record ClientResponse(
        Long id,
        Role role,
        String username,
        String fullName,
        String email,
        String phone,
        String companyName,
        String eik,
        String city,
        String description,
        BigDecimal honorariumPercent,
        boolean enabled,
        LocalDateTime createdAt,
        RatingSummary rating) {
}
