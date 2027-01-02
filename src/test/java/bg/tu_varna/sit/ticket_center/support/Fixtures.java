package bg.tu_varna.sit.ticket_center.support;

import bg.tu_varna.sit.ticket_center.component.AppUserPrincipal;
import bg.tu_varna.sit.ticket_center.model.dto.request.EventForm;
import bg.tu_varna.sit.ticket_center.model.dto.request.SaleForm;
import bg.tu_varna.sit.ticket_center.model.dto.request.SeatCategoryForm;
import bg.tu_varna.sit.ticket_center.model.dto.request.SeatSelection;
import bg.tu_varna.sit.ticket_center.model.entity.*;
import bg.tu_varna.sit.ticket_center.model.enums.EventType;
import bg.tu_varna.sit.ticket_center.model.enums.RequestStatus;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Готови обекти за unit тестовете (без база). */
public final class Fixtures {

    public static final long SEATED = 100;
    public static final long STANDING = 101;

    private Fixtures() {
    }

    public static Organizer organizer(long id) {
        return client(new Organizer(), id, "organizer" + id, "6");
    }

    public static Distributor distributor(long id) {
        return client(new Distributor(), id, "distributor" + id, "10");
    }

    private static <T extends Client> T client(T client, long id, String username, String honorarium) {
        client.setId(id);
        client.setUsername(username);
        client.setPasswordHash("hash");
        client.setFullName("Име " + id);
        client.setEmail(username + "@example.com");
        client.setCompanyName("Фирма " + id);
        client.setCity("Варна");
        client.setHonorariumPercent(new BigDecimal(honorarium));
        client.setCreatedAt(TestClock.START.minusYears(1));
        return client;
    }

    /** Събитие след 20 дни: 5 x 10 номерирани места по 30 € и 100 правостоящи по 12,50 €, до 4 билета на човек. */
    public static Event event(long id, Organizer organizer) {
        Event event = new Event();
        event.setId(id);
        event.setOrganizer(organizer);
        event.setTitle("Летен концерт");
        event.setType(EventType.CONCERT);
        event.setCity("Варна");
        event.setVenue("Летен театър");
        event.setStartsAt(TestClock.START.plusDays(20));
        event.setCreatedAt(TestClock.START.minusDays(10));
        event.setMaxTicketsPerPerson(4);
        SeatCategory seated = category(SEATED, "Партер", "30.00");
        seated.useNumberedSeats(5, 10);
        event.addCategory(seated);
        SeatCategory standing = category(STANDING, "Правостоящи", "12.50");
        standing.useGeneralAdmission(100);
        event.addCategory(standing);
        return event;
    }

    private static SeatCategory category(long id, String name, String price) {
        SeatCategory category = new SeatCategory();
        category.setId(id);
        category.setName(name);
        category.setPrice(new BigDecimal(price));
        return category;
    }

    public static DistributionRequest request(long id, Event event, Distributor distributor, RequestStatus status) {
        DistributionRequest request = new DistributionRequest();
        request.setId(id);
        request.setEvent(event);
        request.setDistributor(distributor);
        request.setStatus(status);
        request.setHonorariumPercent(distributor.getHonorariumPercent());
        request.setCreatedAt(TestClock.START.minusDays(5));
        event.getRequests().add(request);
        return request;
    }

    public static AppUserPrincipal principal(User user) {
        return new AppUserPrincipal(user);
    }

    public static SaleForm sale(String email, SeatSelection... seats) {
        return SaleForm.builder().buyerName("Иван Иванов").buyerEmail(email)
                .seats(new ArrayList<>(List.of(seats))).build();
    }

    public static SeatCategoryForm seated(String name, String price, int rows, int perRow) {
        return SeatCategoryForm.builder().name(name).price(new BigDecimal(price)).seated(true)
                .rowCount(rows).seatsPerRow(perRow).build();
    }

    public static SeatCategoryForm standing(String name, String price, int capacity) {
        return SeatCategoryForm.builder().name(name).price(new BigDecimal(price)).capacity(capacity).build();
    }

    /** Същото събитие като {@link #event}, но като попълнен формуляр. */
    public static EventForm eventForm(Long... distributorIds) {
        return EventForm.builder().title("Летен концерт").type(EventType.CONCERT).city("Варна").venue("Летен театър")
                .startsAt(TestClock.START.plusDays(20)).maxTicketsPerPerson(4)
                .categories(new ArrayList<>(List.of(seated("Партер", "30.00", 5, 10),
                        standing("Правостоящи", "12.50", 100))))
                .distributorIds(Set.of(distributorIds)).build();
    }
}
