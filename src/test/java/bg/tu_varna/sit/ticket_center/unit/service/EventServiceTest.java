package bg.tu_varna.sit.ticket_center.unit.service;

import bg.tu_varna.sit.ticket_center.activity.Activity;
import bg.tu_varna.sit.ticket_center.component.AccessPolicy;
import bg.tu_varna.sit.ticket_center.component.AppUserPrincipal;
import bg.tu_varna.sit.ticket_center.exception.BusinessRuleException;
import bg.tu_varna.sit.ticket_center.exception.ResourceNotFoundException;
import bg.tu_varna.sit.ticket_center.model.dto.request.EventForm;
import bg.tu_varna.sit.ticket_center.model.dto.request.RatingForm;
import bg.tu_varna.sit.ticket_center.model.dto.request.SeatCategoryForm;
import bg.tu_varna.sit.ticket_center.model.entity.*;
import bg.tu_varna.sit.ticket_center.model.enums.EventStatus;
import bg.tu_varna.sit.ticket_center.model.enums.RequestStatus;
import bg.tu_varna.sit.ticket_center.repository.*;
import bg.tu_varna.sit.ticket_center.service.EventMapper;
import bg.tu_varna.sit.ticket_center.service.EventServiceImpl;
import bg.tu_varna.sit.ticket_center.support.TestClock;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.access.AccessDeniedException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static bg.tu_varna.sit.ticket_center.support.Fixtures.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isA;
import static org.mockito.Mockito.*;

@DisplayName("Събития")
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class EventServiceTest {

    @Mock private EventRepository eventRepository;
    @Mock private OrganizerRepository organizerRepository;
    @Mock private DistributorRepository distributorRepository;
    @Mock private DistributionRequestRepository requestRepository;
    @Mock private RatingRepository ratingRepository;
    @Mock private TicketRepository ticketRepository;
    @Mock private EventMapper eventMapper;
    @Mock private ApplicationEventPublisher publisher;

    private EventServiceImpl service;
    private Event event;
    private Distributor first;
    private Distributor second;
    private AppUserPrincipal owner;

    @BeforeEach
    void setUp() {
        service = new EventServiceImpl(eventRepository, organizerRepository, distributorRepository, requestRepository,
                ratingRepository, ticketRepository, eventMapper, new AccessPolicy(), publisher, new TestClock());
        Organizer organizer = organizer(10);
        owner = principal(organizer);
        event = event(1, organizer);
        first = distributor(20);
        second = distributor(21);
        when(organizerRepository.getReferenceById(10L)).thenReturn(organizer);
        when(distributorRepository.findById(20L)).thenReturn(Optional.of(first));
        when(distributorRepository.findById(21L)).thenReturn(Optional.of(second));
        when(eventRepository.findById(1L)).thenReturn(Optional.of(event));
        when(eventRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(event));
    }

    @Test
    @DisplayName("Създаването изпраща заявка до всеки избран разпространител с хонорара му към момента")
    void createSendsRequests() {
        service.create(eventForm(20L, 21L), owner);

        ArgumentCaptor<Event> saved = ArgumentCaptor.forClass(Event.class);
        verify(eventRepository).save(saved.capture());
        assertThat(saved.getValue().getCapacity()).isEqualTo(150);
        assertThat(saved.getValue().getRequests()).hasSize(2).allSatisfy(r -> {
            assertThat(r.getStatus()).isEqualTo(RequestStatus.PENDING);
            assertThat(r.getHonorariumPercent()).isEqualByComparingTo("10");
        });
        verify(publisher).publishEvent(isA(Activity.EventCreated.class));
        verify(publisher, times(2)).publishEvent(isA(Activity.RequestSent.class));
    }

    @Test
    @DisplayName("Не създава събитие в миналото, с повторени видове места или с деактивиран разпространител")
    void createValidates() {
        EventForm past = eventForm(20L);
        past.setStartsAt(TestClock.START);
        assertThatThrownBy(() -> service.create(past, owner)).hasMessageContaining("в бъдещето");

        EventForm repeated = eventForm(20L);
        repeated.setCategories(List.of(standing("VIP", "10", 5), standing(" vip ", "20", 5)));
        assertThatThrownBy(() -> service.create(repeated, owner)).hasMessageContaining("различни имена");

        first.setEnabled(false);
        assertThatThrownBy(() -> service.create(eventForm(20L), owner)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("Редакцията оттегля премахнатите и кани новите разпространители")
    void updateSyncsDistributors() {
        DistributionRequest old = request(5, event, first, RequestStatus.ACCEPTED);

        service.update(1L, unchangedForm(21L), owner);

        assertThat(old.getStatus()).isEqualTo(RequestStatus.WITHDRAWN);
        assertThat(event.getRequests()).hasSize(2);
        assertThat(event.getRequests().get(1).getStatus()).isEqualTo(RequestStatus.PENDING);
        verify(publisher).publishEvent(isA(Activity.RequestWithdrawn.class));
        verify(publisher).publishEvent(isA(Activity.RequestSent.class));
    }

    @Test
    @DisplayName("При продадени билети броят места е заключен, но цената може да се промени")
    void soldCategoryKeepsLayout() {
        when(ticketRepository.countByCategoryId(SEATED)).thenReturn(2L);

        EventForm fewerRows = unchangedForm(20L);
        fewerRows.getCategories().getFirst().setRowCount(4);
        assertThatThrownBy(() -> service.update(1L, fewerRows, owner)).hasMessageContaining("броят на местата");

        EventForm removed = unchangedForm(20L);
        removed.setCategories(List.of(removed.getCategories().getLast()));
        assertThatThrownBy(() -> service.update(1L, removed, owner)).hasMessageContaining("не може да се премахне");

        EventForm newPrice = unchangedForm(20L);
        newPrice.getCategories().getFirst().setPrice(new BigDecimal("35.00"));
        service.update(1L, newPrice, owner);
        assertThat(event.getCategories().getFirst().getPrice()).isEqualByComparingTo("35");
    }

    @Test
    @DisplayName("Отказва редакция върху остаряла версия")
    void rejectsStaleVersion() {
        event.setVersion(3);
        EventForm form = unchangedForm(20L);
        form.setVersion(2L);
        assertThatThrownBy(() -> service.update(1L, form, owner))
                .isInstanceOf(BusinessRuleException.class).hasMessageContaining("променено междувременно");
    }

    @Test
    @DisplayName("Чужд организатор не може да редактира, отменя или оценява")
    void onlyOwnerManages() {
        AppUserPrincipal stranger = principal(organizer(11));
        RatingForm rating = new RatingForm(5, null);
        assertThatThrownBy(() -> service.update(1L, unchangedForm(20L), stranger)).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> service.cancel(1L, stranger)).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> service.rateDistributor(1L, 20L, rating, stranger)).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> service.get(1L, stranger)).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    @DisplayName("Отменено събитие не се променя повече")
    void cancelIsFinal() {
        service.cancel(1L, owner);
        assertThat(event.getStatus()).isEqualTo(EventStatus.CANCELLED);
        assertThatThrownBy(() -> service.cancel(1L, owner)).isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> service.update(1L, unchangedForm(20L), owner)).isInstanceOf(BusinessRuleException.class);
    }

    @Test
    @DisplayName("Оценява се само след края и само разпространител, който е работил")
    void ratingRules() {
        DistributionRequest request = request(5, event, first, RequestStatus.ACCEPTED);
        request(6, event, second, RequestStatus.DECLINED);
        when(requestRepository.findByEventIdAndDistributorId(1L, 20L)).thenReturn(Optional.of(request));
        when(requestRepository.findByEventIdAndDistributorId(1L, 21L)).thenReturn(Optional.of(event.getRequests().get(1)));
        RatingForm form = new RatingForm(4, " Коректни ");

        assertThatThrownBy(() -> service.rateDistributor(1L, 20L, form, owner)).hasMessageContaining("след края");
        event.setStatus(EventStatus.COMPLETED);
        assertThatThrownBy(() -> service.rateDistributor(1L, 21L, form, owner)).hasMessageContaining("не е работил");

        service.rateDistributor(1L, 20L, form, owner);
        ArgumentCaptor<Rating> rating = ArgumentCaptor.forClass(Rating.class);
        verify(ratingRepository).save(rating.capture());
        assertThat(rating.getValue().getScore()).isEqualTo(4);
        assertThat(rating.getValue().getComment()).isEqualTo("Коректни");
    }

    @Test
    @DisplayName("Приключва миналите събития")
    void completesPastEvents() {
        when(eventRepository.findAllByStatusAndStartsAtBefore(EventStatus.ACTIVE, TestClock.START))
                .thenReturn(List.of(event));
        assertThat(service.completePastEvents()).isEqualTo(1);
        assertThat(event.getStatus()).isEqualTo(EventStatus.COMPLETED);
        verify(publisher).publishEvent(any(Activity.EventClosed.class));
    }

    private EventForm unchangedForm(Long... distributorIds) {
        EventForm form = eventForm(distributorIds);
        form.setDistributorIds(Set.of(distributorIds));
        List<SeatCategoryForm> categories = form.getCategories();
        categories.get(0).setId(SEATED);
        categories.get(1).setId(STANDING);
        return form;
    }
}
