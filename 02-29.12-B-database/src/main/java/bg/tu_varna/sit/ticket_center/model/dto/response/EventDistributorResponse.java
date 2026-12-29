package bg.tu_varna.sit.ticket_center.model.dto.response;

import bg.tu_varna.sit.ticket_center.model.enums.RequestStatus;

import java.math.BigDecimal;

/** Разпространител в рамките на едно събитие: заявка, продажби и оценка. */
public record EventDistributorResponse(
        Long requestId,
        Long distributorId,
        String name,
        RequestStatus status,
        BigDecimal honorariumPercent,
        long ticketsSold,
        Integer score) {
}
