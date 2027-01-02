package bg.tu_varna.sit.ticket_center.support;

import bg.tu_varna.sit.ticket_center.component.AppUserPrincipal;
import bg.tu_varna.sit.ticket_center.model.dto.request.CreateClientForm;
import bg.tu_varna.sit.ticket_center.model.dto.request.SaleForm;
import bg.tu_varna.sit.ticket_center.model.dto.request.SeatSelection;
import bg.tu_varna.sit.ticket_center.model.dto.response.EventResponse;
import bg.tu_varna.sit.ticket_center.model.dto.response.SaleResponse;
import bg.tu_varna.sit.ticket_center.model.enums.Role;
import bg.tu_varna.sit.ticket_center.repository.UserRepository;
import bg.tu_varna.sit.ticket_center.service.*;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.function.Supplier;

/** Основа за тестовете с цялото приложение и истинска PostgreSQL. Всеки тест започва с празна база. */
@SpringBootTest(properties = {
        "app.scheduling.enabled=false",
        "app.admin.password=" + IntegrationTest.PASSWORD})
@AutoConfigureMockMvc
@Import(TestEnvironment.class)
public abstract class IntegrationTest {

    protected static final String PASSWORD = "test-password";

    @Autowired protected MockMvc mvc;
    @Autowired protected JdbcTemplate jdbc;
    @Autowired protected TestClock clock;
    @Autowired protected UserRepository userRepository;
    @Autowired protected UserService userService;
    @Autowired protected EventService eventService;
    @Autowired protected DistributionRequestService requestService;
    @Autowired protected SaleService saleService;
    @Autowired private AdminInitializer adminInitializer;

    protected AppUserPrincipal admin;

    @BeforeEach
    void cleanDatabase() {
        clock.reset();
        jdbc.execute("truncate users, organizers, distributors, events, seat_categories, distribution_requests, "
                + "buyers, sales, tickets, ratings, notifications restart identity cascade");
        adminInitializer.run(null);
        admin = principal("admin");
    }

    @AfterEach
    void logOut() {
        SecurityContextHolder.clearContext();
    }

    /** Изпълнява действие от името на потребителя, за да важат и правилата за достъп. */
    protected <T> T as(AppUserPrincipal user, Supplier<T> action) {
        var previous = SecurityContextHolder.getContext().getAuthentication();
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(user, null, user.getAuthorities()));
        try {
            return action.get();
        } finally {
            SecurityContextHolder.getContext().setAuthentication(previous);
        }
    }

    protected void as(AppUserPrincipal user, Runnable action) {
        as(user, () -> {
            action.run();
            return null;
        });
    }

    protected AppUserPrincipal principal(String username) {
        return new AppUserPrincipal(userRepository.findByUsernameIgnoreCase(username).orElseThrow());
    }

    protected AppUserPrincipal createOrganizer(String username) {
        return createClient(Role.ORGANIZER, username, "6");
    }

    protected AppUserPrincipal createDistributor(String username) {
        return createClient(Role.DISTRIBUTOR, username, "10");
    }

    private AppUserPrincipal createClient(Role role, String username, String honorarium) {
        CreateClientForm form = new CreateClientForm();
        form.setRole(role);
        form.setUsername(username);
        form.setPassword(PASSWORD);
        form.setFullName("Име " + username);
        form.setEmail(username + "@example.com");
        form.setCompanyName("Фирма " + username);
        form.setCity("Варна");
        form.setHonorariumPercent(new BigDecimal(honorarium));
        as(admin, () -> userService.createClient(form));
        return principal(username);
    }

    /** Събитието от {@link Fixtures#eventForm}, за което разпространителите вече са приели. */
    protected EventResponse createEvent(AppUserPrincipal organizer, AppUserPrincipal... sellers) {
        Long[] ids = Arrays.stream(sellers).map(AppUserPrincipal::getId).toArray(Long[]::new);
        EventResponse event = as(organizer, () -> eventService.create(Fixtures.eventForm(ids), organizer));
        for (AppUserPrincipal seller : sellers) {
            as(seller, () -> requestService.answer(requestId(event.id(), seller), true, seller));
        }
        return event;
    }

    protected Long requestId(Long eventId, AppUserPrincipal distributor) {
        return as(distributor, () -> requestService.findMine(distributor)).stream()
                .filter(r -> r.eventId().equals(eventId)).findFirst().orElseThrow().id();
    }

    protected SaleResponse sell(EventResponse event, AppUserPrincipal seller, String email, int row, int... seats) {
        Long category = event.categories().getFirst().id();
        SaleForm form = Fixtures.sale(email, Arrays.stream(seats)
                .mapToObj(seat -> new SeatSelection(category, row, seat)).toArray(SeatSelection[]::new));
        return as(seller, () -> saleService.sell(event.id(), form, seller));
    }
}
