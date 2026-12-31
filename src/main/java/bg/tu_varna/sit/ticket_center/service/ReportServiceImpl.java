package bg.tu_varna.sit.ticket_center.service;

import bg.tu_varna.sit.ticket_center.component.AccessPolicy;
import bg.tu_varna.sit.ticket_center.component.AppUserPrincipal;
import bg.tu_varna.sit.ticket_center.exception.BusinessRuleException;
import bg.tu_varna.sit.ticket_center.model.dto.request.ReportFilter;
import bg.tu_varna.sit.ticket_center.model.dto.response.ClientResponse;
import bg.tu_varna.sit.ticket_center.model.dto.response.DistributorReport;
import bg.tu_varna.sit.ticket_center.model.dto.response.EventReport;
import bg.tu_varna.sit.ticket_center.model.entity.Distributor;
import bg.tu_varna.sit.ticket_center.model.entity.Event;
import bg.tu_varna.sit.ticket_center.model.enums.EventStatus;
import bg.tu_varna.sit.ticket_center.repository.DistributorRepository;
import bg.tu_varna.sit.ticket_center.repository.EventRepository;
import bg.tu_varna.sit.ticket_center.repository.EventSpecifications;
import bg.tu_varna.sit.ticket_center.repository.SalesStatisticsDao;
import bg.tu_varna.sit.ticket_center.repository.SalesStatisticsDao.DistributorTypeSales;
import bg.tu_varna.sit.ticket_center.repository.SalesStatisticsDao.EventSales;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Справки за произволен период. Организаторът вижда само своите събития, а
 * разпространителят - само възложените му и само собствените си продажби по тях.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReportServiceImpl implements ReportService {

    private final EventRepository eventRepository;
    private final DistributorRepository distributorRepository;
    private final SalesStatisticsDao statisticsDao;
    private final ClientMapper clientMapper;
    private final AccessPolicy accessPolicy;
    private final Clock clock;

    @Override
    public EventReport events(ReportFilter filter, AppUserPrincipal actor) {
        Period period = period(filter);
        Specification<Event> specification = Specification.allOf(
                accessPolicy.visibleEvents(actor),
                EventSpecifications.startsBetween(period.from().atStartOfDay(), period.to().plusDays(1).atStartOfDay()),
                EventSpecifications.hasType(filter.type()),
                EventSpecifications.hasStatus(filter.status()));
        List<Event> events = eventRepository.findAll(specification, Sort.by("startsAt", "id"));
        Map<Long, EventSales> sales = statisticsDao.salesByEvent(events.stream().map(Event::getId).toList(),
                actor.isDistributor() ? actor.getId() : null);
        List<EventReport.Row> rows = events.stream()
                .map(e -> toRow(e, sales.getOrDefault(e.getId(), EventSales.NONE)))
                .toList();
        return new EventReport(period.from(), period.to(), rows, totals(rows));
    }

    @Override
    public DistributorReport distributors(ReportFilter filter, AppUserPrincipal actor) {
        Period period = period(filter);
        Long organizerId = actor.isOrganizer() ? actor.getId() : null;
        Long distributorId = actor.isDistributor() ? actor.getId() : filter.distributorId();
        Map<Long, List<DistributorReport.Row>> rows = statisticsDao.salesByDistributorAndType(
                        period.from().atStartOfDay(), period.to().plusDays(1).atStartOfDay(), organizerId, distributorId)
                .stream()
                .filter(s -> filter.type() == null || s.type() == filter.type())
                .collect(Collectors.groupingBy(DistributorTypeSales::distributorId,
                        Collectors.mapping(s -> new DistributorReport.Row(s.type(), s.events(), s.tickets(),
                                s.revenue(), s.honorarium()), Collectors.toList())));

        Set<Long> shown = new HashSet<>(rows.keySet());
        if (distributorId != null && isSelectable(distributorId, actor)) {
            shown.add(distributorId);
        }
        Map<Long, Distributor> distributors = distributorRepository.findAllById(shown).stream()
                .collect(Collectors.toMap(Distributor::getId, Function.identity()));
        List<DistributorReport.Section> sections = clientMapper.toResponses(distributors.values()).stream()
                .map(d -> new DistributorReport.Section(d, rows.getOrDefault(d.id(), List.of())))
                .sorted(Comparator.comparingLong(DistributorReport.Section::tickets).reversed())
                .toList();
        return new DistributorReport(period.from(), period.to(), sections);
    }

    @Override
    public List<ClientResponse> selectableDistributors(AppUserPrincipal actor) {
        return clientMapper.toResponses(switch (actor.getRole()) {
            case ADMIN -> distributorRepository.findAllByOrderByCompanyName();
            case ORGANIZER -> distributorRepository.findAllWithSalesForOrganizer(actor.getId());
            case DISTRIBUTOR -> List.<Distributor>of();
        });
    }

    private boolean isSelectable(Long distributorId, AppUserPrincipal actor) {
        return actor.isDistributor()
                || selectableDistributors(actor).stream().anyMatch(d -> d.id().equals(distributorId));
    }

    private EventReport.Row toRow(Event e, EventSales sales) {
        BigDecimal organizerHonorarium = sales.revenue().multiply(e.getOrganizer().getHonorariumPercent())
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        return new EventReport.Row(e.getId(), e.getStartsAt(), e.getTitle(), e.getType(), e.getCity(), e.getVenue(),
                e.getStatus(), e.getOrganizer().getCompanyName(), e.getCapacity(), sales.tickets(), sales.revenue(),
                sales.honorarium(), organizerHonorarium);
    }

    private EventReport.Totals totals(List<EventReport.Row> rows) {
        List<EventReport.Row> counted = rows.stream().filter(r -> r.status() != EventStatus.CANCELLED).toList();
        return new EventReport.Totals(counted.size(),
                counted.stream().mapToLong(EventReport.Row::capacity).sum(),
                counted.stream().mapToLong(EventReport.Row::sold).sum(),
                sum(counted, EventReport.Row::revenue),
                sum(counted, EventReport.Row::distributorHonorarium),
                sum(counted, EventReport.Row::organizerHonorarium));
    }

    private BigDecimal sum(List<EventReport.Row> rows, Function<EventReport.Row, BigDecimal> value) {
        return rows.stream().map(value).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /** По подразбиране - последните 30 дни. */
    private Period period(ReportFilter filter) {
        LocalDate to = filter.to() != null ? filter.to() : LocalDate.now(clock);
        LocalDate from = filter.from() != null ? filter.from() : to.minusDays(30);
        if (from.isAfter(to)) {
            throw new BusinessRuleException("Началната дата трябва да е преди крайната.");
        }
        return new Period(from, to);
    }

    private record Period(LocalDate from, LocalDate to) {
    }
}
