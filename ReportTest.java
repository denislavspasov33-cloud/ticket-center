package bg.tu_varna.sit.ticket_center.integration;

import bg.tu_varna.sit.ticket_center.component.AppUserPrincipal;
import bg.tu_varna.sit.ticket_center.exception.BusinessRuleException;
import bg.tu_varna.sit.ticket_center.model.dto.request.ReportFilter;
import bg.tu_varna.sit.ticket_center.model.dto.response.DistributorReport;
import bg.tu_varna.sit.ticket_center.model.dto.response.EventReport;
import bg.tu_varna.sit.ticket_center.model.dto.response.EventResponse;
import bg.tu_varna.sit.ticket_center.model.enums.EventType;
import bg.tu_varna.sit.ticket_center.service.ReportService;
import bg.tu_varna.sit.ticket_center.support.IntegrationTest;
import bg.tu_varna.sit.ticket_center.support.TestClock;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.Duration;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Справки")
class ReportTest extends IntegrationTest {

    private static final LocalDate TODAY = TestClock.START.toLocalDate();
    private static final LocalDate EVENT_DAY = TODAY.plusDays(20);

    @Autowired private ReportService reportService;

    private AppUserPrincipal owner;
    private AppUserPrincipal otherOwner;
    private AppUserPrincipal first;
    private AppUserPrincipal second;
    private EventResponse event;

    /** Събитие 1: first продава 2 билета, second - 1. Събитие 2 (друг организатор): first продава 3. */
    @BeforeEach
    void setUp() {
        owner = createOrganizer("owner");
        otherOwner = createOrganizer("other-owner");
        first = createDistributor("first");
        second = createDistributor("second");
        event = createEvent(owner, first, second);
        EventResponse other = createEvent(otherOwner, first);
        sell(event, first, "a@example.com", 1, 1, 2);
        sell(event, second, "b@example.com", 2, 1);
        sell(other, first, "c@example.com", 1, 1, 2, 3);
    }

    @Test
    @DisplayName("Организаторът вижда само своите събития с точни суми")
    void eventsForOrganizer() {
        EventReport report = reportService.events(filter(TODAY, EVENT_DAY, null), owner);
        assertThat(report.rows()).hasSize(1);
        assertThat(report.totals().sold()).isEqualTo(3);
        assertThat(report.totals().revenue()).isEqualByComparingTo("90");
        assertThat(report.totals().distributorHonorarium()).isEqualByComparingTo("9");
        assertThat(report.totals().organizerHonorarium()).isEqualByComparingTo("5.40");
    }

    @Test
    @DisplayName("Разпространителят вижда събитията си, но само със собствените си продажби")
    void eventsForDistributor() {
        EventReport report = reportService.events(filter(TODAY, EVENT_DAY, null), first);
        assertThat(report.rows()).extracting(EventReport.Row::sold).containsExactlyInAnyOrder(2L, 3L);
        assertThat(reportService.events(filter(TODAY, EVENT_DAY, null), second).totals().sold()).isEqualTo(1);
    }

    @Test
    @DisplayName("Периодът включва и двата крайни дни; видът филтрира")
    void eventPeriodAndType() {
        assertThat(reportService.events(filter(EVENT_DAY, EVENT_DAY, null), admin).rows()).hasSize(2);
        assertThat(reportService.events(filter(TODAY, EVENT_DAY.minusDays(1), null), admin).rows()).isEmpty();
        assertThat(reportService.events(filter(TODAY, EVENT_DAY, EventType.SPORT), admin).rows()).isEmpty();
        assertThatThrownBy(() -> reportService.events(filter(EVENT_DAY, TODAY, null), admin))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    @DisplayName("Отменените събития се показват, но не влизат в сумите")
    void cancelledAreNotCounted() {
        as(owner, () -> eventService.cancel(event.id(), owner));
        EventReport report = reportService.events(filter(TODAY, EVENT_DAY, null), owner);
        assertThat(report.rows()).hasSize(1);
        assertThat(report.totals().events()).isZero();
        assertThat(report.totals().revenue()).isEqualByComparingTo("0");
        assertThat(reportService.distributors(filter(TODAY, TODAY, null), owner).sections()).isEmpty();
    }

    @Test
    @DisplayName("Справката за разпространители е по дата на продажбата и според ролята")
    void distributors() {
        DistributorReport all = reportService.distributors(filter(TODAY, TODAY, null), admin);
        assertThat(all.sections()).extracting(DistributorReport.Section::tickets).containsExactly(5L, 1L);
        assertThat(all.sections().getFirst().rows().getFirst().type()).isEqualTo(EventType.CONCERT);
        assertThat(all.sections().getFirst().rows().getFirst().events()).isEqualTo(2);

        assertThat(reportService.distributors(filter(TODAY, TODAY, null), owner).sections())
                .extracting(DistributorReport.Section::tickets).containsExactly(2L, 1L);
        assertThat(reportService.distributors(filter(TODAY, TODAY, null), second).sections())
                .extracting(s -> s.distributor().username()).containsExactly("second");
        assertThat(reportService.distributors(filter(TODAY.plusDays(1), TODAY.plusDays(2), null), admin).sections())
                .isEmpty();
    }

    @Test
    @DisplayName("Разпространител не може да поиска чужда справка")
    void distributorCannotAskForOthers() {
        ReportFilter filter = new ReportFilter(TODAY, TODAY, null, null, first.getId());
        assertThat(reportService.distributors(filter, second).sections())
                .extracting(s -> s.distributor().username()).containsExactly("second");
        assertThat(reportService.selectableDistributors(otherOwner)).extracting(d -> d.username())
                .containsExactly("first");
    }

    @Test
    @DisplayName("Без зададен период показва последните 30 дни")
    void defaultPeriod() {
        clock.advance(Duration.ofDays(29));
        assertThat(reportService.distributors(filter(null, null, null), admin).sections()).hasSize(2);
        clock.advance(Duration.ofDays(3));
        assertThat(reportService.distributors(filter(null, null, null), admin).sections()).isEmpty();
    }

    private static ReportFilter filter(LocalDate from, LocalDate to, EventType type) {
        return new ReportFilter(from, to, type, null, null);
    }
}
