package bg.tu_varna.sit.ticket_center.integration;

import bg.tu_varna.sit.ticket_center.component.AppUserPrincipal;
import bg.tu_varna.sit.ticket_center.exception.BusinessRuleException;
import bg.tu_varna.sit.ticket_center.model.dto.request.EventFilter;
import bg.tu_varna.sit.ticket_center.model.dto.request.EventForm;
import bg.tu_varna.sit.ticket_center.model.dto.request.RatingForm;
import bg.tu_varna.sit.ticket_center.model.dto.response.EventDistributorResponse;
import bg.tu_varna.sit.ticket_center.model.dto.response.EventResponse;
import bg.tu_varna.sit.ticket_center.model.dto.response.NotificationResponse;
import bg.tu_varna.sit.ticket_center.model.enums.EventStatus;
import bg.tu_varna.sit.ticket_center.model.enums.NotificationType;
import bg.tu_varna.sit.ticket_center.service.NotificationService;
import bg.tu_varna.sit.ticket_center.service.ReminderService;
import bg.tu_varna.sit.ticket_center.support.Fixtures;
import bg.tu_varna.sit.ticket_center.support.IntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.AccessDeniedException;

import java.time.Duration;
import java.util.List;

import static bg.tu_varna.sit.ticket_center.model.enums.NotificationType.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Живот на събитието")
class EventLifecycleTest extends IntegrationTest {

    @Autowired private NotificationService notificationService;
    @Autowired private ReminderService reminderService;

    private AppUserPrincipal owner;
    private AppUserPrincipal seller;
    private EventResponse event;

    @BeforeEach
    void setUp() {
        owner = createOrganizer("owner");
        seller = createDistributor("seller");
        event = createEvent(owner, seller);
    }

    @Test
    @DisplayName("Заявката и отговорът стигат като известия до точните профили")
    void requestNotifications() {
        assertThat(received(seller)).containsExactly(NEW_REQUEST);
        assertThat(received(owner)).containsExactly(REQUEST_ANSWERED);
        assertThat(received(createDistributor("other"))).isEmpty();
    }

    @Test
    @DisplayName("Периодичните известия: обобщение веднъж за новите продажби, после предупреждение за непродадени")
    void periodicNotifications() {
        clock.advance(Duration.ofHours(1));
        sell(event, seller, "a@example.com", 1, 1, 2);
        clock.advance(Duration.ofHours(1));
        assertThat(reminderService.sendSalesSummaries()).isEqualTo(1);
        clock.advance(Duration.ofHours(1));
        assertThat(reminderService.sendSalesSummaries()).isZero();
        assertThat(reminderService.sendUnsoldWarnings()).isZero();

        clock.advance(Duration.ofDays(14));
        assertThat(reminderService.sendUnsoldWarnings()).isEqualTo(2);
        assertThat(reminderService.sendUnsoldWarnings()).isZero();
        assertThat(received(owner)).containsExactly(UPCOMING_UNSOLD, SALES_SUMMARY, REQUEST_ANSWERED);
        assertThat(received(seller)).containsExactly(UPCOMING_UNSOLD, NEW_REQUEST);
    }

    @Test
    @DisplayName("Всеки вижда само своите събития")
    void visibility() {
        AppUserPrincipal otherOwner = createOrganizer("other-owner");
        AppUserPrincipal otherSeller = createDistributor("other-seller");
        EventFilter all = new EventFilter(null, null, null);

        for (AppUserPrincipal allowed : List.of(admin, owner, seller)) {
            assertThat(eventService.search(all, 0, allowed).items()).hasSize(1);
            assertThat(eventService.get(event.id(), allowed).title()).isEqualTo("Летен концерт");
        }
        for (AppUserPrincipal stranger : List.of(otherOwner, otherSeller)) {
            assertThat(eventService.search(all, 0, stranger).items()).isEmpty();
            assertThatThrownBy(() -> eventService.get(event.id(), stranger)).isInstanceOf(AccessDeniedException.class);
        }
    }

    @Test
    @DisplayName("Търсенето не различава главни и малки букви на кирилица")
    void searchIgnoresCase() {
        assertThat(eventService.search(new EventFilter("ЛЕТЕН", null, null), 0, owner).items()).hasSize(1);
        assertThat(eventService.search(new EventFilter("варн", null, null), 0, owner).items()).hasSize(1);
        assertThat(eventService.search(new EventFilter("100%", null, null), 0, owner).items()).isEmpty();
    }

    @Test
    @DisplayName("Разпространителят не вижда условията на другите разпространители")
    void hidesOtherDistributors() {
        AppUserPrincipal second = createDistributor("second");
        EventForm form = editForm(seller.getId(), second.getId());
        as(owner, () -> eventService.update(event.id(), form, owner));
        assertThat(eventService.get(event.id(), owner).distributors()).hasSize(2);
        assertThat(eventService.get(event.id(), second).distributors())
                .extracting(EventDistributorResponse::distributorId).containsExactly(second.getId());
    }

    @Test
    @DisplayName("Оттегленият разпространител спира да продава, а продажбите му остават")
    void withdrawnDistributorStopsSelling() {
        sell(event, seller, "a@example.com", 1, 1);
        AppUserPrincipal second = createDistributor("second");
        EventForm form = editForm(second.getId());

        as(owner, () -> eventService.update(event.id(), form, owner));

        assertThatThrownBy(() -> sell(event, seller, "b@example.com", 1, 2)).isInstanceOf(AccessDeniedException.class);
        assertThat(eventService.get(event.id(), owner).sold()).isEqualTo(1);
        assertThat(received(seller)).startsWith(REQUEST_WITHDRAWN);
    }

    @Test
    @DisplayName("Размяна на имената на два вида места се записва")
    void swapsCategoryNames() {
        EventForm form = editForm(seller.getId());
        form.getCategories().get(0).setName("Правостоящи");
        form.getCategories().get(1).setName("Партер");
        EventResponse updated = as(owner, () -> eventService.update(event.id(), form, owner));
        assertThat(updated.categories().getFirst().name()).isEqualTo("Правостоящи");
    }

    @Test
    @DisplayName("Отмяната известява разпространителя и спира продажбите")
    void cancelStopsSales() {
        as(owner, () -> eventService.cancel(event.id(), owner));
        assertThat(received(seller)).startsWith(EVENT_CANCELLED);
        assertThatThrownBy(() -> sell(event, seller, "a@example.com", 1, 1)).isInstanceOf(BusinessRuleException.class);
    }

    @Test
    @DisplayName("След края събитието приключва и разпространителят получава рейтинг; повторната оценка замества първата")
    void ratingAfterCompletion() {
        clock.advance(Duration.ofDays(21));
        assertThat(eventService.completePastEvents()).isEqualTo(1);
        assertThat(eventService.get(event.id(), owner).status()).isEqualTo(EventStatus.COMPLETED);

        as(owner, () -> eventService.rateDistributor(event.id(), seller.getId(), new RatingForm(2, null), owner));
        as(owner, () -> eventService.rateDistributor(event.id(), seller.getId(), new RatingForm(5, "Отлично"), owner));

        var rating = as(owner, () -> userService.getDistributor(seller.getId())).rating();
        assertThat(rating.count()).isEqualTo(1);
        assertThat(rating.average().doubleValue()).isEqualTo(5.0);
    }

    private EventForm editForm(Long... distributorIds) {
        EventForm form = Fixtures.eventForm(distributorIds);
        for (int i = 0; i < 2; i++) {
            form.getCategories().get(i).setId(event.categories().get(i).id());
        }
        return form;
    }

    private List<NotificationType> received(AppUserPrincipal user) {
        return notificationService.findMine(user, 0).items().stream().map(NotificationResponse::type).toList();
    }
}
