package bg.tu_varna.sit.ticket_center.unit.service;

import bg.tu_varna.sit.ticket_center.activity.Activity;
import bg.tu_varna.sit.ticket_center.component.AccessPolicy;
import bg.tu_varna.sit.ticket_center.component.AppUserPrincipal;
import bg.tu_varna.sit.ticket_center.exception.BusinessRuleException;
import bg.tu_varna.sit.ticket_center.exception.ResourceNotFoundException;
import bg.tu_varna.sit.ticket_center.model.dto.request.SaleForm;
import bg.tu_varna.sit.ticket_center.model.dto.request.SeatSelection;
import bg.tu_varna.sit.ticket_center.model.dto.response.SaleResponse;
import bg.tu_varna.sit.ticket_center.model.dto.response.TicketResponse;
import bg.tu_varna.sit.ticket_center.model.entity.*;
import bg.tu_varna.sit.ticket_center.model.enums.EventStatus;
import bg.tu_varna.sit.ticket_center.model.enums.RequestStatus;
import bg.tu_varna.sit.ticket_center.repository.*;
import bg.tu_varna.sit.ticket_center.service.SaleServiceImpl;
import bg.tu_varna.sit.ticket_center.support.TestClock;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.access.AccessDeniedException;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static bg.tu_varna.sit.ticket_center.support.Fixtures.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isA;
import static org.mockito.Mockito.*;

@DisplayName("Продажба на билети")
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SaleServiceTest {

    private static final long EVENT_ID = 1;
    private static final String EMAIL = "ivan@example.com";

    @Mock private EventRepository eventRepository;
    @Mock private DistributionRequestRepository requestRepository;
    @Mock private BuyerRepository buyerRepository;
    @Mock private SaleRepository saleRepository;
    @Mock private TicketRepository ticketRepository;
    @Mock private SalesStatisticsDao statisticsDao;
    @Mock private ApplicationEventPublisher publisher;

    private final TestClock clock = new TestClock();
    private SaleServiceImpl service;
    private Event event;
    private DistributionRequest request;
    private AppUserPrincipal seller;

    @BeforeEach
    void setUp() {
        service = new SaleServiceImpl(eventRepository, requestRepository, buyerRepository, saleRepository,
                ticketRepository, statisticsDao, new AccessPolicy(), publisher, clock);
        event = event(EVENT_ID, organizer(10));
        Distributor distributor = distributor(20);
        request = request(5, event, distributor, RequestStatus.ACCEPTED);
        seller = principal(distributor);
        when(eventRepository.findByIdForUpdate(EVENT_ID)).thenReturn(Optional.of(event));
        when(requestRepository.findByEventIdAndDistributorId(EVENT_ID, 20L)).thenReturn(Optional.of(request));
        when(buyerRepository.save(any())).thenAnswer(i -> i.getArgument(0));
    }

    @Test
    @DisplayName("Смята сумата и хонорара и издава билет за всяко място")
    void sellsSeatsAndStandingTickets() {
        SaleForm form = sale(EMAIL, new SeatSelection(SEATED, 1, 1), new SeatSelection(SEATED, 1, 2));
        form.setQuantities(Map.of(STANDING, 1));

        SaleResponse sale = service.sell(EVENT_ID, form, seller);

        assertThat(sale.totalAmount()).isEqualByComparingTo("72.50");
        assertThat(sale.honorariumAmount()).isEqualByComparingTo("7.25");
        assertThat(sale.tickets()).hasSize(3);
        assertThat(sale.tickets()).extracting(TicketResponse::code).doesNotHaveDuplicates()
                .allMatch(code -> code.matches("[2-9A-HJ-NP-Z]{12}"));
        verify(saleRepository).saveAndFlush(any(Sale.class));
        verify(publisher).publishEvent(isA(Activity.TicketsSold.class));
    }

    @Test
    @DisplayName("Хонорарът е по процента от заявката, а не по сегашния в профила")
    void usesHonorariumFromRequest() {
        request.setHonorariumPercent(new BigDecimal("5"));
        SaleResponse sale = service.sell(EVENT_ID, sale(EMAIL, new SeatSelection(SEATED, 1, 1)), seller);
        assertThat(sale.honorariumAmount()).isEqualByComparingTo("1.50");
    }

    @Test
    @DisplayName("Не продава вече продадено място")
    void rejectsTakenSeat() {
        TicketRepository.TakenSeat taken = mock(TicketRepository.TakenSeat.class);
        when(taken.getCategoryId()).thenReturn(SEATED);
        when(taken.getSeatRow()).thenReturn(2);
        when(taken.getSeatNumber()).thenReturn(3);
        when(ticketRepository.findTakenSeats(EVENT_ID)).thenReturn(List.of(taken));

        assertRejected(sale(EMAIL, new SeatSelection(SEATED, 2, 3)), "вече е продадено");
    }

    @Test
    @DisplayName("Не приема едно място два пъти и място извън залата")
    void rejectsInvalidSeats() {
        SeatSelection seat = new SeatSelection(SEATED, 1, 1);
        assertRejected(sale(EMAIL, seat, seat), "повече от веднъж");
        assertRejected(sale(EMAIL, new SeatSelection(SEATED, 6, 1)), "Няма място");
        assertRejected(sale(EMAIL, new SeatSelection(999L, 1, 1)), "Няма място");
        assertRejected(sale(EMAIL, new SeatSelection(STANDING, 1, 1)), "Няма място");
    }

    @Test
    @DisplayName("Не продава повече от свободните правостоящи места")
    void rejectsMoreThanFree() {
        when(statisticsDao.ticketsByCategory(EVENT_ID)).thenReturn(Map.of(STANDING, 98L));
        SaleForm form = sale(EMAIL);
        form.setQuantities(Map.of(STANDING, 3));
        assertRejected(form, "останали 2");
    }

    @Test
    @DisplayName("Иска поне едно място")
    void rejectsEmptySale() {
        assertRejected(sale(EMAIL), "поне едно място");
    }

    @Test
    @DisplayName("Ограничението на човек брои и предишните му покупки, без значение от главни букви в имейла")
    void limitIncludesEarlierPurchases() {
        Buyer buyer = new Buyer();
        buyer.setId(7L);
        when(buyerRepository.findByEmail(EMAIL)).thenReturn(Optional.of(buyer));
        when(ticketRepository.countByEventAndBuyer(EVENT_ID, 7L)).thenReturn(3L);

        assertRejected(sale(" Ivan@Example.com", new SeatSelection(SEATED, 1, 1), new SeatSelection(SEATED, 1, 2)),
                "вече има 3");
        assertThat(service.sell(EVENT_ID, sale(EMAIL, new SeatSelection(SEATED, 1, 1)), seller).tickets()).hasSize(1);
    }

    @ParameterizedTest(name = "заявка {0}")
    @EnumSource(value = RequestStatus.class, names = "ACCEPTED", mode = EnumSource.Mode.EXCLUDE)
    @DisplayName("Продава само разпространител с приета заявка")
    void requiresAcceptedRequest(RequestStatus status) {
        request.setStatus(status);
        SaleForm form = sale(EMAIL, new SeatSelection(SEATED, 1, 1));
        assertThatThrownBy(() -> service.sell(EVENT_ID, form, seller)).isInstanceOf(AccessDeniedException.class);
        verify(saleRepository, never()).saveAndFlush(any());
    }

    @Test
    @DisplayName("Не продава за отменено и за започнало събитие")
    void rejectsClosedEvent() {
        SaleForm form = sale(EMAIL, new SeatSelection(SEATED, 1, 1));
        event.setStatus(EventStatus.CANCELLED);
        assertRejected(form, "не е в продажба");
        event.setStatus(EventStatus.ACTIVE);
        clock.advance(Duration.ofDays(21));
        assertRejected(form, "не е в продажба");
    }

    @Test
    @DisplayName("Продажбата се вижда от продавача, организатора и администратора, но не и от други")
    void hidesSaleFromOthers() {
        Sale sale = new Sale();
        sale.setId(3L);
        sale.setEvent(event);
        sale.setDistributor(request.getDistributor());
        sale.setBuyer(new Buyer());
        when(saleRepository.findById(3L)).thenReturn(Optional.of(sale));
        User admin = new User();
        admin.setId(99L);

        for (User allowed : List.of(admin, event.getOrganizer(), request.getDistributor())) {
            assertThat(service.get(3L, principal(allowed)).id()).isEqualTo(3L);
        }
        for (User stranger : List.of(organizer(11), distributor(21))) {
            assertThatThrownBy(() -> service.get(3L, principal(stranger))).isInstanceOf(AccessDeniedException.class);
        }
        assertThatThrownBy(() -> service.get(4L, seller)).isInstanceOf(ResourceNotFoundException.class);
    }

    private void assertRejected(SaleForm form, String reason) {
        assertThatThrownBy(() -> service.sell(EVENT_ID, form, seller))
                .isInstanceOf(BusinessRuleException.class).hasMessageContaining(reason);
        verify(publisher, never()).publishEvent(any(Object.class));
    }
}
