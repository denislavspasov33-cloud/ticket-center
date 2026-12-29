package bg.tu_varna.sit.ticket_center.repository;

import bg.tu_varna.sit.ticket_center.model.entity.DistributionRequest;
import bg.tu_varna.sit.ticket_center.model.entity.Event;
import bg.tu_varna.sit.ticket_center.model.enums.EventStatus;
import bg.tu_varna.sit.ticket_center.model.enums.EventType;
import bg.tu_varna.sit.ticket_center.model.enums.RequestStatus;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Locale;

/** Условия за търсене на събития, които се комбинират според филтъра и ролята. */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class EventSpecifications {

    public static Specification<Event> ofOrganizer(Long organizerId) {
        return (event, query, cb) -> cb.equal(event.get("organizer").get("id"), organizerId);
    }

    public static Specification<Event> assignedTo(Long distributorId, Collection<RequestStatus> statuses) {
        return (event, query, cb) -> {
            var sub = query.subquery(Long.class);
            var request = sub.from(DistributionRequest.class);
            sub.select(request.get("id")).where(
                    cb.equal(request.get("event"), event),
                    cb.equal(request.get("distributor").get("id"), distributorId),
                    request.get("status").in(statuses));
            return cb.exists(sub);
        };
    }

    public static Specification<Event> hasStatus(EventStatus status) {
        return (event, query, cb) -> status == null ? null : cb.equal(event.get("status"), status);
    }

    public static Specification<Event> hasType(EventType type) {
        return (event, query, cb) -> type == null ? null : cb.equal(event.get("type"), type);
    }

    /** Начална дата в интервала [from, to). */
    public static Specification<Event> startsBetween(LocalDateTime from, LocalDateTime to) {
        return (event, query, cb) -> cb.and(
                cb.greaterThanOrEqualTo(event.get("startsAt"), from),
                cb.lessThan(event.get("startsAt"), to));
    }

    public static Specification<Event> containsText(String text) {
        if (text == null || text.isBlank()) {
            return (event, query, cb) -> null;
        }
        String pattern = "%" + text.trim().toLowerCase(Locale.ROOT)
                .replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
        return (event, query, cb) -> cb.or(
                cb.like(cb.lower(event.get("title")), pattern, '\\'),
                cb.like(cb.lower(event.get("city")), pattern, '\\'),
                cb.like(cb.lower(event.get("venue")), pattern, '\\'));
    }
}
