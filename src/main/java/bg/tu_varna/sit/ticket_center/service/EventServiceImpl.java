package bg.tu_varna.sit.ticket_center.service;

import bg.tu_varna.sit.ticket_center.activity.Activity;
import bg.tu_varna.sit.ticket_center.component.AccessPolicy;
import bg.tu_varna.sit.ticket_center.component.AppUserPrincipal;
import bg.tu_varna.sit.ticket_center.exception.BusinessRuleException;
import bg.tu_varna.sit.ticket_center.exception.ResourceNotFoundException;
import bg.tu_varna.sit.ticket_center.model.dto.request.EventFilter;
import bg.tu_varna.sit.ticket_center.model.dto.request.EventForm;
import bg.tu_varna.sit.ticket_center.model.dto.request.RatingForm;
import bg.tu_varna.sit.ticket_center.model.dto.request.SeatCategoryForm;
import bg.tu_varna.sit.ticket_center.model.dto.response.EventResponse;
import bg.tu_varna.sit.ticket_center.model.dto.response.EventSummaryResponse;
import bg.tu_varna.sit.ticket_center.model.dto.response.PageResponse;
import bg.tu_varna.sit.ticket_center.model.entity.*;
import bg.tu_varna.sit.ticket_center.model.enums.EventStatus;
import bg.tu_varna.sit.ticket_center.model.enums.RequestStatus;
import bg.tu_varna.sit.ticket_center.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class EventServiceImpl implements EventService {

    private static final int PAGE_SIZE = 20;

    private final EventRepository eventRepository;
    private final OrganizerRepository organizerRepository;
    private final DistributorRepository distributorRepository;
    private final DistributionRequestRepository requestRepository;
    private final RatingRepository ratingRepository;
    private final TicketRepository ticketRepository;
    private final EventMapper eventMapper;
    private final AccessPolicy accessPolicy;
    private final ApplicationEventPublisher publisher;
    private final Clock clock;

    @Override
    @Transactional(readOnly = true)
    public PageResponse<EventSummaryResponse> search(EventFilter filter, int page, AppUserPrincipal actor) {
        Specification<Event> specification = Specification.allOf(
                accessPolicy.visibleEvents(actor),
                EventSpecifications.containsText(filter.text()),
                EventSpecifications.hasType(filter.type()),
                EventSpecifications.hasStatus(filter.status()));
        // Предстоящите - от най-близкото напред; в останалите случаи - най-новите първи.
        Sort sort = filter.status() == EventStatus.ACTIVE
                ? Sort.by("startsAt", "id") : Sort.by(Sort.Direction.DESC, "startsAt", "id");
        Page<Event> events = eventRepository.findAll(specification,
                PageRequest.of(Math.max(page, 0), PAGE_SIZE, sort));
        return new PageResponse<>(eventMapper.toSummaries(events.getContent()), events.getNumber(),
                events.getTotalPages(), events.getTotalElements());
    }

    @Override
    @Transactional(readOnly = true)
    public EventResponse get(Long id, AppUserPrincipal actor) {
        Event event = find(id);
        accessPolicy.requireCanView(event, actor);
        return eventMapper.toResponse(event, actor);
    }

    @Override
    @PreAuthorize("hasRole('ORGANIZER')")
    public EventResponse create(EventForm form, AppUserPrincipal actor) {
        requireFuture(form.getStartsAt());
        requireUniqueCategoryNames(form.getCategories());

        Event event = new Event();
        event.setOrganizer(organizerRepository.getReferenceById(actor.getId()));
        event.setCreatedAt(now());
        applyDetails(event, form);
        for (SeatCategoryForm categoryForm : form.getCategories()) {
            SeatCategory category = new SeatCategory();
            applyLayout(category, categoryForm);
            applyNameAndPrice(category, categoryForm);
            event.addCategory(category);
        }
        eventRepository.save(event);
        publisher.publishEvent(new Activity.EventCreated(event));
        syncDistributors(event, form.getDistributorIds());
        eventRepository.flush();
        return eventMapper.toResponse(event, actor);
    }

    @Override
    @PreAuthorize("hasRole('ORGANIZER')")
    public EventResponse update(Long id, EventForm form, AppUserPrincipal actor) {
        Event event = findOwnedForUpdate(id, actor);
        requireOnSale(event);
        if (form.getVersion() != null && form.getVersion() != event.getVersion()) {
            throw new BusinessRuleException(
                    "Събитието е променено междувременно. Отворете го отново и повторете редакцията.");
        }
        requireFuture(form.getStartsAt());
        requireUniqueCategoryNames(form.getCategories());

        boolean notable = !event.getTitle().equals(form.getTitle().trim())
                || !event.getStartsAt().equals(form.getStartsAt())
                || !event.getCity().equals(form.getCity().trim())
                || !event.getVenue().equals(form.getVenue().trim());
        applyDetails(event, form);
        syncCategories(event, form.getCategories());
        publisher.publishEvent(new Activity.EventUpdated(event, notable));
        syncDistributors(event, form.getDistributorIds());
        eventRepository.flush();
        return eventMapper.toResponse(event, actor);
    }

    @Override
    @PreAuthorize("hasRole('ORGANIZER')")
    public void cancel(Long id, AppUserPrincipal actor) {
        Event event = findOwnedForUpdate(id, actor);
        requireOnSale(event);
        event.setStatus(EventStatus.CANCELLED);
        publisher.publishEvent(new Activity.EventClosed(event));
    }

    @Override
    @PreAuthorize("hasRole('ORGANIZER')")
    public void rateDistributor(Long eventId, Long distributorId, RatingForm form, AppUserPrincipal actor) {
        Event event = find(eventId);
        accessPolicy.requireOwner(event, actor);
        if (event.getStatus() != EventStatus.COMPLETED) {
            throw new BusinessRuleException("Разпространител се оценява след края на събитието.");
        }
        DistributionRequest request = requestRepository.findByEventIdAndDistributorId(eventId, distributorId)
                .filter(r -> r.getStatus() == RequestStatus.ACCEPTED || r.getStatus() == RequestStatus.WITHDRAWN)
                .orElseThrow(() -> new BusinessRuleException("Този разпространител не е работил по събитието."));

        Rating rating = ratingRepository.findByEventIdAndDistributorId(eventId, distributorId).orElseGet(Rating::new);
        rating.setEvent(event);
        rating.setDistributor(request.getDistributor());
        rating.setScore(form.getScore());
        rating.setComment(blankToNull(form.getComment()));
        rating.setCreatedAt(now());
        ratingRepository.save(rating);
        publisher.publishEvent(new Activity.DistributorRated(rating));
    }

    @Override
    public int completePastEvents() {
        List<Event> past = eventRepository.findAllByStatusAndStartsAtBefore(EventStatus.ACTIVE, now());
        past.forEach(event -> {
            event.setStatus(EventStatus.COMPLETED);
            publisher.publishEvent(new Activity.EventClosed(event));
        });
        return past.size();
    }

    private void applyDetails(Event event, EventForm form) {
        event.setTitle(form.getTitle().trim());
        event.setDescription(blankToNull(form.getDescription()));
        event.setType(form.getType());
        event.setCity(form.getCity().trim());
        event.setVenue(form.getVenue().trim());
        event.setAddress(blankToNull(form.getAddress()));
        event.setStartsAt(form.getStartsAt());
        event.setMaxTicketsPerPerson(form.getMaxTicketsPerPerson());
    }

    /** Вид места с продадени билети може да сменя име и цена, но не и броя или подредбата на местата. */
    private void syncCategories(Event event, List<SeatCategoryForm> forms) {
        Map<Long, SeatCategory> existing = event.getCategories().stream()
                .collect(Collectors.toMap(SeatCategory::getId, Function.identity()));
        Set<Long> kept = forms.stream().map(SeatCategoryForm::getId).filter(Objects::nonNull)
                .collect(Collectors.toSet());

        for (SeatCategory category : List.copyOf(existing.values())) {
            if (!kept.contains(category.getId())) {
                requireNoSales(category, "не може да се премахне");
                event.getCategories().remove(category);
            }
        }
        for (SeatCategoryForm form : forms) {
            SeatCategory category = form.getId() == null ? new SeatCategory() : existing.get(form.getId());
            if (category == null) {
                throw new ResourceNotFoundException("Няма такъв вид места в събитието");
            }
            if (category.getId() == null) {
                applyLayout(category, form);
                applyNameAndPrice(category, form);
                event.addCategory(category);
            } else {
                if (isLayoutChanged(category, form)) {
                    requireNoSales(category, "не може да се промени броят на местата");
                    applyLayout(category, form);
                }
                applyNameAndPrice(category, form);
            }
        }
    }

    private void requireNoSales(SeatCategory category, String consequence) {
        if (ticketRepository.countByCategoryId(category.getId()) > 0) {
            throw new BusinessRuleException("За „%s“ има продадени билети и %s."
                    .formatted(category.getName(), consequence));
        }
    }

    private boolean isLayoutChanged(SeatCategory category, SeatCategoryForm form) {
        if (category.isSeated() != form.isSeated()) {
            return true;
        }
        return form.isSeated()
                ? !category.getRowCount().equals(form.getRowCount())
                || !category.getSeatsPerRow().equals(form.getSeatsPerRow())
                : category.getCapacity() != form.getCapacity();
    }

    private void applyLayout(SeatCategory category, SeatCategoryForm form) {
        if (form.isSeated()) {
            category.useNumberedSeats(form.getRowCount(), form.getSeatsPerRow());
        } else {
            category.useGeneralAdmission(form.getCapacity());
        }
    }

    private void applyNameAndPrice(SeatCategory category, SeatCategoryForm form) {
        category.setName(form.getName().trim());
        category.setPrice(form.getPrice());
    }

    /** Изпраща заявки до новоизбраните и оттегля тези на премахнатите разпространители. */
    private void syncDistributors(Event event, Set<Long> selectedIds) {
        for (DistributionRequest request : event.getRequests()) {
            boolean open = request.getStatus() == RequestStatus.PENDING || request.getStatus() == RequestStatus.ACCEPTED;
            if (open && !selectedIds.contains(request.getDistributor().getId())) {
                request.setStatus(RequestStatus.WITHDRAWN);
                publisher.publishEvent(new Activity.RequestWithdrawn(request));
            }
        }
        selectedIds.forEach(id -> invite(event, id));
    }

    private void invite(Event event, Long distributorId) {
        DistributionRequest request = event.getRequests().stream()
                .filter(r -> r.getDistributor().getId().equals(distributorId))
                .findFirst().orElse(null);
        if (request != null && (request.getStatus() == RequestStatus.PENDING
                || request.getStatus() == RequestStatus.ACCEPTED)) {
            return;
        }
        Distributor distributor = distributorRepository.findById(distributorId)
                .filter(Distributor::isEnabled)
                .orElseThrow(() -> new ResourceNotFoundException("Няма такъв активен разпространител"));
        if (request == null) {
            request = new DistributionRequest();
            request.setEvent(event);
            request.setDistributor(distributor);
            event.getRequests().add(request);
        }
        request.setStatus(RequestStatus.PENDING);
        request.setHonorariumPercent(distributor.getHonorariumPercent());
        request.setCreatedAt(now());
        request.setRespondedAt(null);
        requestRepository.save(request);
        publisher.publishEvent(new Activity.RequestSent(request));
    }

    private void requireUniqueCategoryNames(List<SeatCategoryForm> categories) {
        long unique = categories.stream().map(c -> c.getName().trim().toLowerCase(Locale.ROOT)).distinct().count();
        if (unique < categories.size()) {
            throw new BusinessRuleException("Видовете места трябва да са с различни имена.");
        }
    }

    private void requireFuture(LocalDateTime startsAt) {
        if (!startsAt.isAfter(now())) {
            throw new BusinessRuleException("Началото на събитието трябва да е в бъдещето.");
        }
    }

    private void requireOnSale(Event event) {
        if (!event.isOnSale(now())) {
            throw new BusinessRuleException("Събитието е приключило или отменено и не може да се променя.");
        }
    }

    private Event find(Long id) {
        return eventRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Няма такова събитие"));
    }

    private Event findOwnedForUpdate(Long id, AppUserPrincipal actor) {
        Event event = eventRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Няма такова събитие"));
        accessPolicy.requireOwner(event, actor);
        return event;
    }

    private LocalDateTime now() {
        return LocalDateTime.now(clock);
    }

    private static String blankToNull(String text) {
        return text == null || text.isBlank() ? null : text.trim();
    }
}
