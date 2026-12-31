package bg.tu_varna.sit.ticket_center.service;

import bg.tu_varna.sit.ticket_center.activity.Activity;
import bg.tu_varna.sit.ticket_center.component.AppUserPrincipal;
import bg.tu_varna.sit.ticket_center.exception.BusinessRuleException;
import bg.tu_varna.sit.ticket_center.exception.ResourceNotFoundException;
import bg.tu_varna.sit.ticket_center.model.dto.response.DistributionRequestResponse;
import bg.tu_varna.sit.ticket_center.model.entity.DistributionRequest;
import bg.tu_varna.sit.ticket_center.model.entity.Event;
import bg.tu_varna.sit.ticket_center.model.enums.RequestStatus;
import bg.tu_varna.sit.ticket_center.repository.DistributionRequestRepository;
import bg.tu_varna.sit.ticket_center.repository.EventRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class DistributionRequestServiceImpl implements DistributionRequestService {

    private final DistributionRequestRepository requestRepository;
    private final EventRepository eventRepository;
    private final ApplicationEventPublisher publisher;
    private final Clock clock;

    @Override
    @Transactional(readOnly = true)
    @PreAuthorize("hasRole('DISTRIBUTOR')")
    public List<DistributionRequestResponse> findMine(AppUserPrincipal actor) {
        return requestRepository.findAllByDistributorIdOrderByCreatedAtDesc(actor.getId()).stream()
                .map(this::toResponse).toList();
    }

    @Override
    @Transactional
    @PreAuthorize("hasRole('DISTRIBUTOR')")
    public void answer(Long requestId, boolean accept, AppUserPrincipal actor) {
        Long eventId = requestRepository.findEventId(requestId, actor.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Няма такава заявка"));
        // Организаторът може да оттегля заявката в същия момент, затова първо се заключва
        // събитието и чак след това се чете състоянието на заявката.
        Event event = eventRepository.findByIdForUpdate(eventId).orElseThrow();
        DistributionRequest request = requestRepository.findById(requestId).orElseThrow();
        if (request.getStatus() != RequestStatus.PENDING) {
            throw new BusinessRuleException("На тази заявка вече е отговорено.");
        }
        LocalDateTime now = LocalDateTime.now(clock);
        if (!event.isOnSale(now)) {
            throw new BusinessRuleException("Събитието вече не е в продажба.");
        }
        request.setStatus(accept ? RequestStatus.ACCEPTED : RequestStatus.DECLINED);
        request.setRespondedAt(now);
        publisher.publishEvent(new Activity.RequestAnswered(request));
    }

    private DistributionRequestResponse toResponse(DistributionRequest r) {
        Event e = r.getEvent();
        return new DistributionRequestResponse(r.getId(), e.getId(), e.getTitle(), e.getType(), e.getCity(),
                e.getStartsAt(), e.getStatus(), e.getOrganizer().getCompanyName(), r.getDistributor().getId(),
                r.getDistributor().getCompanyName(), r.getStatus(), r.getHonorariumPercent(), r.getCreatedAt(),
                r.getRespondedAt());
    }
}
