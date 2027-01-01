package bg.tu_varna.sit.ticket_center.demo;

import bg.tu_varna.sit.ticket_center.model.entity.*;
import bg.tu_varna.sit.ticket_center.model.enums.EventStatus;
import bg.tu_varna.sit.ticket_center.model.enums.NotificationType;
import bg.tu_varna.sit.ticket_center.model.enums.RequestStatus;
import bg.tu_varna.sit.ticket_center.repository.*;
import bg.tu_varna.sit.ticket_center.service.NotificationService;
import bg.tu_varna.sit.ticket_center.service.ReminderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Профил demo: попълва празна база с измислени данни. При вече попълнена база не прави нищо. */
@Log4j2
@Component
@Profile("demo")
@Order(2)
@RequiredArgsConstructor
public class DemoDataSeeder implements ApplicationRunner {

    private static final long SEED = 2026;
    private static final int HISTORY_EVENTS = 260;
    private static final String PASSWORD = "demo1234";
    private static final int BATCH = 1000;

    private final OrganizerRepository organizerRepository;
    private final DistributorRepository distributorRepository;
    private final EventRepository eventRepository;
    private final RatingRepository ratingRepository;
    private final NotificationService notificationService;
    private final ReminderService reminderService;
    private final PasswordEncoder passwordEncoder;
    private final JdbcTemplate jdbc;
    private final Clock clock;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (organizerRepository.count() > 0) {
            return;
        }
        long start = System.nanoTime();
        DemoData data = new DemoDataGenerator(SEED, LocalDateTime.now(clock)).generate(HISTORY_EVENTS);
        String hash = passwordEncoder.encode(PASSWORD);
        List<Organizer> organizers = new ArrayList<>();
        List<Distributor> distributors = new ArrayList<>();
        for (int i = 0; i < data.organizers().size(); i++) {
            organizers.add(organizerRepository.save(
                    fill(new Organizer(), data.organizers().get(i), "organizer" + (i + 1), hash)));
        }
        for (int i = 0; i < data.distributors().size(); i++) {
            distributors.add(distributorRepository.save(
                    fill(new Distributor(), data.distributors().get(i), "distributor" + (i + 1), hash)));
        }

        List<Event> events = data.events().stream().map(e -> saveEvent(e, organizers, distributors)).toList();
        addPendingRequests(events, distributors);
        eventRepository.flush();
        saveSales(data, events, distributors);

        reminderService.sendSalesSummaries();
        reminderService.sendUnsoldWarnings();
        log.info("Демонстрационни данни: {} събития за {} ms. Вход: organizer1..{}, distributor1..{}, парола {}",
                events.size(), (System.nanoTime() - start) / 1_000_000, organizers.size(), distributors.size(), PASSWORD);
    }

    private <T extends Client> T fill(T client, DemoData.Client source, String username, String hash) {
        client.setUsername(username);
        client.setPasswordHash(hash);
        client.setFullName(source.fullName());
        client.setEmail(username + "@example.com");
        client.setPhone("+359 52 000 000");
        client.setCompanyName(source.companyName());
        client.setCity(source.city());
        client.setDescription(source.description());
        client.setHonorariumPercent(BigDecimal.valueOf(source.honorarium()));
        client.setCreatedAt(LocalDateTime.now(clock).minusYears(2).minusMonths(4));
        return client;
    }

    private Event saveEvent(DemoData.Event source, List<Organizer> organizers, List<Distributor> distributors) {
        Event event = new Event();
        event.setOrganizer(organizers.get(source.organizer()));
        event.setTitle(source.title());
        event.setDescription(source.description());
        event.setType(source.type());
        event.setCity(source.city());
        event.setVenue(source.venue());
        event.setStartsAt(source.startsAt());
        event.setCreatedAt(source.createdAt());
        event.setMaxTicketsPerPerson(source.maxPerPerson());
        event.setStatus(source.status());
        for (DemoData.Category c : source.categories()) {
            SeatCategory category = new SeatCategory();
            category.setName(c.name());
            category.setPrice(BigDecimal.valueOf(c.price()));
            if (c.seated()) {
                category.useNumberedSeats(c.rows(), c.perRow());
            } else {
                category.useGeneralAdmission(c.capacity());
            }
            event.addCategory(category);
        }
        for (DemoData.Assignment a : source.assignments()) {
            addRequest(event, distributors.get(a.distributor()), a.status(), source.createdAt());
        }
        eventRepository.save(event);
        for (DemoData.Rating r : source.ratings()) {
            Rating rating = new Rating();
            rating.setEvent(event);
            rating.setDistributor(distributors.get(r.distributor()));
            rating.setScore(r.score());
            rating.setComment(r.comment());
            rating.setCreatedAt(r.createdAt());
            ratingRepository.save(rating);
        }
        return event;
    }

    private DistributionRequest addRequest(Event event, Distributor distributor, RequestStatus status,
                                           LocalDateTime createdAt) {
        DistributionRequest request = new DistributionRequest();
        request.setEvent(event);
        request.setDistributor(distributor);
        request.setStatus(status);
        request.setHonorariumPercent(distributor.getHonorariumPercent());
        request.setCreatedAt(createdAt);
        request.setRespondedAt(status == RequestStatus.PENDING ? null : createdAt.plusHours(3));
        event.getRequests().add(request);
        return request;
    }

    /** Две чакащи заявки към първия разпространител, за да се види и тази стъпка. */
    private void addPendingRequests(List<Event> events, List<Distributor> distributors) {
        Distributor first = distributors.getFirst();
        events.stream()
                .filter(e -> e.getStatus() == EventStatus.ACTIVE)
                .filter(e -> e.getRequests().stream().noneMatch(r -> r.getDistributor() == first))
                .limit(2)
                .forEach(e -> {
                    addRequest(e, first, RequestStatus.PENDING, LocalDateTime.now(clock));
                    notificationService.send(first, NotificationType.NEW_REQUEST, e,
                            "%s ви кани да продавате билети за „%s“.".formatted(
                                    e.getOrganizer().getCompanyName(), e.getTitle()));
                });
    }

    /** Десетките хиляди билети се записват на партиди с JDBC, защото през JPA е бавно. */
    private void saveSales(DemoData data, List<Event> events, List<Distributor> distributors) {
        List<Object[]> buyers = new ArrayList<>();
        for (int i = 0; i < data.buyers().size(); i++) {
            DemoData.Buyer b = data.buyers().get(i);
            buyers.add(new Object[]{i + 1L, b.fullName(), b.email(), b.phone()});
        }
        List<Object[]> sales = new ArrayList<>();
        List<Object[]> tickets = new ArrayList<>();
        for (int i = 0; i < events.size(); i++) {
            Event event = events.get(i);
            // Hibernate връща видовете в реда на добавяне, т.е. индексите съвпадат с генерираните.
            List<SeatCategory> categories = event.getCategories();
            for (DemoData.Sale sale : data.events().get(i).sales()) {
                long saleId = sales.size() + 1L;
                BigDecimal total = BigDecimal.ZERO;
                for (DemoData.Seat seat : sale.seats()) {
                    SeatCategory category = categories.get(seat.category());
                    total = total.add(category.getPrice());
                    tickets.add(new Object[]{saleId, category.getId(), seat.row(), seat.number(), category.getPrice(),
                            "DEMO%08d".formatted(tickets.size() + 1)});
                }
                Distributor distributor = distributors.get(sale.distributor());
                BigDecimal honorarium = total.multiply(distributor.getHonorariumPercent())
                        .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
                sales.add(new Object[]{saleId, event.getId(), distributor.getId(), sale.buyer() + 1L, sale.soldAt(),
                        total, honorarium});
            }
        }
        insert("INSERT INTO buyers (id, full_name, email, phone) VALUES (?, ?, ?, ?)", buyers);
        insert("INSERT INTO sales (id, event_id, distributor_id, buyer_id, sold_at, total_amount, honorarium_amount) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?)", sales);
        insert("INSERT INTO tickets (sale_id, seat_category_id, seat_row, seat_number, price, code) "
                + "VALUES (?, ?, ?, ?, ?, ?)", tickets);
        jdbc.execute("SELECT setval(pg_get_serial_sequence('buyers', 'id'), (SELECT max(id) FROM buyers))");
        jdbc.execute("SELECT setval(pg_get_serial_sequence('sales', 'id'), (SELECT max(id) FROM sales))");
    }

    private void insert(String sql, List<Object[]> rows) {
        for (int i = 0; i < rows.size(); i += BATCH) {
            jdbc.batchUpdate(sql, rows.subList(i, Math.min(rows.size(), i + BATCH)));
        }
    }
}
