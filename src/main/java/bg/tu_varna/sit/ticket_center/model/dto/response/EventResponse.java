package bg.tu_varna.sit.ticket_center.model.dto.response;

import bg.tu_varna.sit.ticket_center.model.enums.EventStatus;
import bg.tu_varna.sit.ticket_center.model.enums.EventType;
import bg.tu_varna.sit.ticket_center.model.enums.RequestStatus;

import java.time.LocalDateTime;
import java.util.List;

public record EventResponse(
        Long id,
        String title,
        String description,
        EventType type,
        String city,
        String venue,
        String address,
        LocalDateTime startsAt,
        int maxTicketsPerPerson,
        EventStatus status,
        boolean onSale,
        Long organizerId,
        String organizerName,
        LocalDateTime createdAt,
        long version,
        List<SeatCategoryResponse> categories,
        List<EventDistributorResponse> distributors) {

    public int capacity() {
        return categories.stream().mapToInt(SeatCategoryResponse::capacity).sum();
    }

    public long sold() {
        return categories.stream().mapToLong(SeatCategoryResponse::sold).sum();
    }

    public long free() {
        return capacity() - sold();
    }

    public int soldPercent() {
        return capacity() == 0 ? 0 : (int) Math.round(100.0 * sold() / capacity());
    }

    /** Може ли разпространителят да продава билети в момента. */
    public boolean canBeSoldBy(Long distributorId) {
        return onSale && distributors.stream()
                .anyMatch(d -> d.distributorId().equals(distributorId) && d.status() == RequestStatus.ACCEPTED);
    }
}
