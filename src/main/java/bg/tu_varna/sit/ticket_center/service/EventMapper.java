package bg.tu_varna.sit.ticket_center.service;

import bg.tu_varna.sit.ticket_center.component.AppUserPrincipal;
import bg.tu_varna.sit.ticket_center.model.dto.response.*;
import bg.tu_varna.sit.ticket_center.model.entity.DistributionRequest;
import bg.tu_varna.sit.ticket_center.model.entity.Event;
import bg.tu_varna.sit.ticket_center.model.entity.Rating;
import bg.tu_varna.sit.ticket_center.repository.RatingRepository;
import bg.tu_varna.sit.ticket_center.repository.SalesStatisticsDao;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class EventMapper {

    private final SalesStatisticsDao statisticsDao;
    private final RatingRepository ratingRepository;
    private final Clock clock;

    public List<EventSummaryResponse> toSummaries(List<Event> events) {
        var sales = statisticsDao.salesByEvent(events.stream().map(Event::getId).toList(), null);
        return events.stream()
                .map(e -> new EventSummaryResponse(e.getId(), e.getTitle(), e.getType(), e.getCity(), e.getVenue(),
                        e.getStartsAt(), e.getStatus(), e.getOrganizer().getId(), e.getOrganizer().getCompanyName(),
                        e.getCapacity(), sales.getOrDefault(e.getId(), SalesStatisticsDao.EventSales.NONE).tickets()))
                .toList();
    }

    /** Разпространителят вижда само собствената си заявка, не и условията на останалите. */
    public EventResponse toResponse(Event event, AppUserPrincipal viewer) {
        Map<Long, Long> soldByCategory = statisticsDao.ticketsByCategory(event.getId());
        Map<Long, Long> soldByDistributor = statisticsDao.ticketsByDistributor(event.getId());
        Map<Long, Integer> scores = ratingRepository.findAllByEventId(event.getId()).stream()
                .collect(Collectors.toMap(r -> r.getDistributor().getId(), Rating::getScore));

        var categories = event.getCategories().stream()
                .map(c -> new SeatCategoryResponse(c.getId(), c.getName(), c.getPrice(), c.isSeated(),
                        c.getRowCount(), c.getSeatsPerRow(), c.getCapacity(),
                        soldByCategory.getOrDefault(c.getId(), 0L)))
                .toList();
        var distributors = event.getRequests().stream()
                .filter(r -> !viewer.isDistributor() || r.getDistributor().getId().equals(viewer.getId()))
                .map(r -> toDistributor(r, soldByDistributor, scores))
                .toList();
        return new EventResponse(event.getId(), event.getTitle(), event.getDescription(), event.getType(),
                event.getCity(), event.getVenue(), event.getAddress(), event.getStartsAt(),
                event.getMaxTicketsPerPerson(), event.getStatus(), event.isOnSale(LocalDateTime.now(clock)),
                event.getOrganizer().getId(), event.getOrganizer().getCompanyName(), event.getCreatedAt(),
                event.getVersion(), categories, distributors);
    }

    private EventDistributorResponse toDistributor(DistributionRequest request, Map<Long, Long> sold,
                                                   Map<Long, Integer> scores) {
        Long distributorId = request.getDistributor().getId();
        return new EventDistributorResponse(request.getId(), distributorId, request.getDistributor().getCompanyName(),
                request.getStatus(), request.getHonorariumPercent(), sold.getOrDefault(distributorId, 0L),
                scores.get(distributorId));
    }
}
