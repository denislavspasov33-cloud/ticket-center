package bg.tu_varna.sit.ticket_center.unit.service;

import bg.tu_varna.sit.ticket_center.component.Formatter;
import bg.tu_varna.sit.ticket_center.configuration.AppProperties;
import bg.tu_varna.sit.ticket_center.model.entity.Event;
import bg.tu_varna.sit.ticket_center.model.enums.EventStatus;
import bg.tu_varna.sit.ticket_center.model.enums.NotificationType;
import bg.tu_varna.sit.ticket_center.model.enums.RequestStatus;
import bg.tu_varna.sit.ticket_center.repository.EventRepository;
import bg.tu_varna.sit.ticket_center.repository.NotificationRepository;
import bg.tu_varna.sit.ticket_center.repository.SalesStatisticsDao;
import bg.tu_varna.sit.ticket_center.repository.SalesStatisticsDao.EventSales;
import bg.tu_varna.sit.ticket_center.service.NotificationService;
import bg.tu_varna.sit.ticket_center.service.ReminderService;
import bg.tu_varna.sit.ticket_center.support.TestClock;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static bg.tu_varna.sit.ticket_center.support.Fixtures.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@DisplayName("Периодични известия")
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ReminderServiceTest {

    @Mock private EventRepository eventRepository;
    @Mock private NotificationRepository notificationRepository;
    @Mock private SalesStatisticsDao statisticsDao;
    @Mock private NotificationService notificationService;

    private ReminderService service;
    private Event event;

    @BeforeEach
    void setUp() {
        AppProperties properties = new AppProperties(TestClock.ZONE, null,
                new AppProperties.Notifications(7, 48), null);
        service = new ReminderService(eventRepository, notificationRepository, statisticsDao, notificationService,
                properties, new TestClock(), new Formatter());
        event = event(1, organizer(10));
        request(5, event, distributor(20), RequestStatus.ACCEPTED);
        request(6, event, distributor(21), RequestStatus.PENDING);
        event.setStartsAt(TestClock.START.plusDays(1));
        when(eventRepository.findAllByStatus(EventStatus.ACTIVE)).thenReturn(List.of(event));
        when(eventRepository.findAllByStatusAndStartsAtBetween(EventStatus.ACTIVE, TestClock.START,
                TestClock.START.plusDays(7))).thenReturn(List.of(event));
        sold(30);
    }

    @Test
    @DisplayName("Непродадени билети: известява собственика и приелите разпространители")
    void warnsOwnerAndAcceptedDistributors() {
        assertThat(service.sendUnsoldWarnings()).isEqualTo(2);
        verify(notificationService).send(eq(event.getOrganizer()), eq(NotificationType.UPCOMING_UNSOLD), eq(event),
                eq("„Летен концерт“ започва утре, а непродадени са 120 от 150 билета."));
        verify(notificationService).send(eq(event.getRequests().getFirst().getDistributor()), any(), any(), any());
    }

    @Test
    @DisplayName("Непродадени билети: не праща при разпродадено събитие и не повтаря в рамките на 48 часа")
    void doesNotRepeatWarnings() {
        sold(150);
        assertThat(service.sendUnsoldWarnings()).isZero();
        sold(30);
        when(notificationRepository.existsByRecipientIdAndEventIdAndTypeAndCreatedAtAfter(anyLong(), eq(1L),
                eq(NotificationType.UPCOMING_UNSOLD), eq(TestClock.START.minusHours(48)))).thenReturn(true);
        assertThat(service.sendUnsoldWarnings()).isZero();
    }

    @Test
    @DisplayName("Обобщение: брои продажбите след предишното и мълчи, ако няма нови")
    void summarizesNewSales() {
        var last = TestClock.START.minusDays(1);
        when(notificationRepository.lastSentAt(1L, NotificationType.SALES_SUMMARY)).thenReturn(Optional.of(last));
        when(statisticsDao.ticketsSoldSince(1L, last)).thenReturn(5L, 0L);

        assertThat(service.sendSalesSummaries()).isEqualTo(1);
        verify(notificationService).send(eq(event.getOrganizer()), eq(NotificationType.SALES_SUMMARY), eq(event),
                contains("нови продажби за 5 билета. Общо 30 от 150 места"));
        assertThat(service.sendSalesSummaries()).isZero();
    }

    private void sold(long tickets) {
        when(statisticsDao.salesByEvent(List.of(1L), null))
                .thenReturn(Map.of(1L, new EventSales(tickets, new BigDecimal("900.00"), BigDecimal.TEN)));
    }
}
