package bg.tu_varna.sit.ticket_center.component;

import bg.tu_varna.sit.ticket_center.model.entity.Event;
import bg.tu_varna.sit.ticket_center.model.enums.RequestStatus;
import bg.tu_varna.sit.ticket_center.repository.EventSpecifications;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;

import java.util.EnumSet;

/** Правилата кой до кое събитие има достъп - на едно място за всички услуги. */
@Component
public class AccessPolicy {

    public void requireOwner(Event event, AppUserPrincipal actor) {
        if (!isOwner(event, actor)) {
            throw new AccessDeniedException("Събитието принадлежи на друг организатор");
        }
    }

    /** Администраторът вижда всичко, организаторът - своите, разпространителят - възложените му. */
    public void requireCanView(Event event, AppUserPrincipal actor) {
        boolean assigned = actor.isDistributor() && event.getRequests().stream()
                .anyMatch(r -> r.getDistributor().getId().equals(actor.getId()));
        if (!actor.isAdmin() && !isOwner(event, actor) && !assigned) {
            throw new AccessDeniedException("Нямате достъп до това събитие");
        }
    }

    /** Събитията, които потребителят вижда в списъците и справките. */
    public Specification<Event> visibleEvents(AppUserPrincipal actor) {
        return switch (actor.getRole()) {
            case ADMIN -> Specification.unrestricted();
            case ORGANIZER -> EventSpecifications.ofOrganizer(actor.getId());
            case DISTRIBUTOR -> EventSpecifications.assignedTo(actor.getId(),
                    EnumSet.of(RequestStatus.ACCEPTED, RequestStatus.WITHDRAWN));
        };
    }

    public boolean isOwner(Event event, AppUserPrincipal actor) {
        return actor.isOrganizer() && event.getOrganizer().getId().equals(actor.getId());
    }
}
