package bg.tu_varna.sit.ticket_center.service;

import bg.tu_varna.sit.ticket_center.activity.Activity;
import bg.tu_varna.sit.ticket_center.component.AccessPolicy;
import bg.tu_varna.sit.ticket_center.component.AppUserPrincipal;
import bg.tu_varna.sit.ticket_center.exception.BusinessRuleException;
import bg.tu_varna.sit.ticket_center.exception.ResourceNotFoundException;
import bg.tu_varna.sit.ticket_center.model.dto.request.SaleForm;
import bg.tu_varna.sit.ticket_center.model.dto.request.SeatSelection;
import bg.tu_varna.sit.ticket_center.model.dto.response.*;
import bg.tu_varna.sit.ticket_center.model.dto.response.SeatMapResponse.CategorySeats;
import bg.tu_varna.sit.ticket_center.model.entity.*;
import bg.tu_varna.sit.ticket_center.model.enums.RequestStatus;
import bg.tu_varna.sit.ticket_center.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SaleServiceImpl implements SaleService {

    private static final int PAGE_SIZE = 25;
    private static final long ANY = -1;
    /** Без лесно бъркащи се знаци като 0/O и 1/I. */
    private static final String CODE_ALPHABET = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ";
    private static final int CODE_LENGTH = 12;

    private final EventRepository eventRepository;
    private final DistributionRequestRepository requestRepository;
    private final BuyerRepository buyerRepository;
    private final SaleRepository saleRepository;
    private final TicketRepository ticketRepository;
    private final SalesStatisticsDao statisticsDao;
    private final AccessPolicy accessPolicy;
    private final ApplicationEventPublisher publisher;
    private final Clock clock;
    private final SecureRandom random = new SecureRandom();

    @Override
    @Transactional(readOnly = true)
    public SeatMapResponse getSeatMap(Long eventId, AppUserPrincipal actor) {
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new ResourceNotFoundException("Няма такова събитие"));
        accessPolicy.requireCanView(event, actor);
        Map<Long, Set<String>> taken = takenSeats(eventId);
        Map<Long, Long> sold = statisticsDao.ticketsByCategory(eventId);
        return new SeatMapResponse(eventId, event.getMaxTicketsPerPerson(), event.getCategories().stream()
                .map(c -> new CategorySeats(c.getId(), c.getName(), c.getPrice(), c.isSeated(), c.getRowCount(),
                        c.getSeatsPerRow(), c.getCapacity() - sold.getOrDefault(c.getId(), 0L),
                        taken.getOrDefault(c.getId(), Set.of())))
                .toList());
    }

    @Override
    @Transactional
    @PreAuthorize("hasRole('DISTRIBUTOR')")
    public SaleResponse sell(Long eventId, SaleForm form, AppUserPrincipal actor) {
        // Заключването нарежда едновременните продажби за събитието една след друга,
        // така че проверките за свободни места и за ограничението на човек са верни.
        Event event = eventRepository.findByIdForUpdate(eventId)
                .orElseThrow(() -> new ResourceNotFoundException("Няма такова събитие"));
        DistributionRequest request = requestRepository.findByEventIdAndDistributorId(eventId, actor.getId())
                .filter(r -> r.getStatus() == RequestStatus.ACCEPTED)
                .orElseThrow(() -> new AccessDeniedException("Нямате приета заявка за това събитие"));
        LocalDateTime now = LocalDateTime.now(clock);
        if (!event.isOnSale(now)) {
            throw new BusinessRuleException("Събитието не е в продажба.");
        }

        List<Ticket> tickets = new ArrayList<>(ticketsForSeats(event, form.getSeats()));
        tickets.addAll(ticketsWithoutSeats(event, form.getQuantities(), statisticsDao.ticketsByCategory(eventId)));
        if (tickets.isEmpty()) {
            throw new BusinessRuleException("Изберете поне едно място.");
        }
        Buyer buyer = findOrCreateBuyer(form);
        requireWithinLimit(event, buyer, tickets.size());

        Sale sale = new Sale();
        sale.setEvent(event);
        sale.setDistributor(request.getDistributor());
        sale.setBuyer(buyer);
        sale.setSoldAt(now);
        tickets.forEach(sale::addTicket);
        sale.setHonorariumAmount(sale.getTotalAmount().multiply(request.getHonorariumPercent())
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP));
        saleRepository.saveAndFlush(sale);
        publisher.publishEvent(new Activity.TicketsSold(sale));
        return toResponse(sale);
    }

    @Override
    @Transactional(readOnly = true)
    public SaleResponse get(Long id, AppUserPrincipal actor) {
        Sale sale = saleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Няма такава продажба"));
        boolean mine = sale.getDistributor().getId().equals(actor.getId());
        if (!actor.isAdmin() && !mine && !accessPolicy.isOwner(sale.getEvent(), actor)) {
            throw new AccessDeniedException("Нямате достъп до тази продажба");
        }
        return toResponse(sale);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<SaleSummaryResponse> search(Long eventId, int page, AppUserPrincipal actor) {
        return PageResponse.of(saleRepository.search(
                actor.isOrganizer() ? actor.getId() : ANY,
                actor.isDistributor() ? actor.getId() : ANY,
                eventId == null ? ANY : eventId,
                PageRequest.of(Math.max(page, 0), PAGE_SIZE)));
    }

    private List<Ticket> ticketsForSeats(Event event, List<SeatSelection> seats) {
        if (seats == null || seats.isEmpty()) {
            return List.of();
        }
        if (new HashSet<>(seats).size() < seats.size()) {
            throw new BusinessRuleException("Едно и също място е избрано повече от веднъж.");
        }
        Map<Long, SeatCategory> categories = categoriesById(event);
        Map<Long, Set<String>> taken = takenSeats(event.getId());
        return seats.stream().map(seat -> {
            SeatCategory category = categories.get(seat.categoryId());
            if (category == null || !category.hasSeat(seat.row(), seat.seat())) {
                throw new BusinessRuleException("Няма място ред %d, място %d.".formatted(seat.row(), seat.seat()));
            }
            if (taken.getOrDefault(category.getId(), Set.of()).contains(seat.row() + ":" + seat.seat())) {
                throw new BusinessRuleException("%s, ред %d, място %d вече е продадено. Изберете друго."
                        .formatted(category.getName(), seat.row(), seat.seat()));
            }
            return newTicket(category, seat.row(), seat.seat());
        }).toList();
    }

    private List<Ticket> ticketsWithoutSeats(Event event, Map<Long, Integer> quantities, Map<Long, Long> sold) {
        List<Ticket> tickets = new ArrayList<>();
        if (quantities == null) {
            return tickets;
        }
        Map<Long, SeatCategory> categories = categoriesById(event);
        quantities.forEach((categoryId, quantity) -> {
            if (quantity == null || quantity == 0) {
                return;
            }
            SeatCategory category = categories.get(categoryId);
            if (category == null || category.isSeated() || quantity < 0) {
                throw new BusinessRuleException("За този вид места се избират конкретни ред и място.");
            }
            long free = category.getCapacity() - sold.getOrDefault(categoryId, 0L);
            if (quantity > free) {
                throw new BusinessRuleException("За „%s“ са останали %d свободни места."
                        .formatted(category.getName(), free));
            }
            for (int i = 0; i < quantity; i++) {
                tickets.add(newTicket(category, null, null));
            }
        });
        return tickets;
    }

    private void requireWithinLimit(Event event, Buyer buyer, int requested) {
        long bought = buyer.getId() == null ? 0 : ticketRepository.countByEventAndBuyer(event.getId(), buyer.getId());
        int limit = event.getMaxTicketsPerPerson();
        if (bought + requested > limit) {
            throw new BusinessRuleException(bought == 0
                    ? "Едно лице може да купи най-много %d билета за това събитие.".formatted(limit)
                    : "Едно лице може да купи най-много %d билета за това събитие, а този купувач вече има %d."
                            .formatted(limit, bought));
        }
    }

    private Buyer findOrCreateBuyer(SaleForm form) {
        String email = form.getBuyerEmail().trim().toLowerCase(Locale.ROOT);
        Buyer buyer = buyerRepository.findByEmail(email).orElseGet(Buyer::new);
        buyer.setEmail(email);
        buyer.setFullName(form.getBuyerName().trim());
        if (form.getBuyerPhone() != null && !form.getBuyerPhone().isBlank()) {
            buyer.setPhone(form.getBuyerPhone().trim());
        }
        return buyerRepository.save(buyer);
    }

    private Ticket newTicket(SeatCategory category, Integer row, Integer seat) {
        Ticket ticket = new Ticket();
        ticket.setCategory(category);
        ticket.setSeatRow(row);
        ticket.setSeatNumber(seat);
        ticket.setPrice(category.getPrice());
        ticket.setCode(newCode());
        return ticket;
    }

    private String newCode() {
        return random.ints(CODE_LENGTH, 0, CODE_ALPHABET.length())
                .mapToObj(i -> String.valueOf(CODE_ALPHABET.charAt(i)))
                .collect(Collectors.joining());
    }

    private Map<Long, SeatCategory> categoriesById(Event event) {
        return event.getCategories().stream().collect(Collectors.toMap(SeatCategory::getId, Function.identity()));
    }

    private Map<Long, Set<String>> takenSeats(Long eventId) {
        return ticketRepository.findTakenSeats(eventId).stream().collect(Collectors.groupingBy(
                TicketRepository.TakenSeat::getCategoryId,
                Collectors.mapping(t -> t.getSeatRow() + ":" + t.getSeatNumber(), Collectors.toSet())));
    }

    private SaleResponse toResponse(Sale sale) {
        Event event = sale.getEvent();
        Buyer buyer = sale.getBuyer();
        return new SaleResponse(sale.getId(), sale.getSoldAt(), event.getId(), event.getTitle(), event.getStartsAt(),
                event.getCity(), event.getVenue(), sale.getDistributor().getCompanyName(), buyer.getFullName(),
                buyer.getEmail(), buyer.getPhone(), sale.getTotalAmount(), sale.getHonorariumAmount(),
                sale.getTickets().stream()
                        .map(t -> new TicketResponse(t.getCode(), t.getCategory().getName(), t.getSeatRow(),
                                t.getSeatNumber(), t.getPrice()))
                        .toList());
    }
}
