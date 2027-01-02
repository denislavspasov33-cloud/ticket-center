package bg.tu_varna.sit.ticket_center.unit.ai;

import bg.tu_varna.sit.ticket_center.ai.EventHistory;
import bg.tu_varna.sit.ticket_center.ai.EventHistory.TicketSale;
import bg.tu_varna.sit.ticket_center.ai.Feature;
import bg.tu_varna.sit.ticket_center.ai.FeatureExtractor;
import bg.tu_varna.sit.ticket_center.ai.TrackRecord;
import bg.tu_varna.sit.ticket_center.model.enums.EventType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

@DisplayName("История и признаци за модела")
class TrackRecordTest {

    private static final LocalDateTime DAY = LocalDateTime.of(2026, 6, 1, 20, 0);
    private static final long GOOD = 1;
    private static final long WEAK = 2;

    @Test
    @DisplayName("Не ползва събития, приключили след разглеждания момент")
    void doesNotLookIntoTheFuture() {
        List<EventHistory> past = List.of(event(1, DAY, 50, GOOD));
        List<EventHistory> withFuture = List.of(event(1, DAY, 50, GOOD), event(2, DAY.plusDays(30), 100, GOOD));
        LocalDateTime asOf = DAY.plusDays(10);
        EventHistory current = event(3, DAY.plusDays(40), 20, GOOD);
        FeatureExtractor extractor = new FeatureExtractor();

        assertThat(extractor.extract(current, asOf, new TrackRecord(withFuture, List.of())))
                .isEqualTo(extractor.extract(current, asOf, new TrackRecord(past, List.of())));
    }

    @Test
    @DisplayName("Признаците за момент не зависят от продажбите след него")
    void ignoresLaterSales() {
        TrackRecord history = new TrackRecord(List.of(event(1, DAY, 50, GOOD)), List.of());
        LocalDateTime start = DAY.plusDays(40);
        LocalDateTime asOf = start.minusDays(10);
        var early = List.of(new TicketSale(asOf.minusDays(5), 10));
        var withLater = List.of(new TicketSale(asOf.minusDays(5), 10), new TicketSale(asOf.plusDays(2), 50));
        FeatureExtractor extractor = new FeatureExtractor();

        assertThat(extractor.extract(event(2, start, withLater, GOOD), asOf, history))
                .isEqualTo(extractor.extract(event(2, start, early, GOOD), asOf, history));
    }

    @Test
    @DisplayName("Разпространител с пълни зали е по-силен от такъв с празни; непознатият е неутрален")
    void measuresStrength() {
        List<EventHistory> history = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            history.add(event(i, DAY.plusDays(i), 90, GOOD));
            history.add(event(100 + i, DAY.plusDays(i), 30, WEAK));
        }
        TrackRecord record = new TrackRecord(history, List.of());
        LocalDateTime asOf = DAY.plusDays(60);

        assertThat(record.strength(GOOD, EventType.CONCERT, asOf)).isGreaterThan(0.15);
        assertThat(record.strength(WEAK, EventType.CONCERT, asOf)).isLessThan(-0.15);
        assertThat(record.strength(3, EventType.CONCERT, asOf)).isZero();
        assertThat(record.typeAverage(EventType.CONCERT, asOf)).isEqualTo(0.6, within(0.01));
    }

    @Test
    @DisplayName("Темпът показва кога събитието изпреварва обичайното")
    void measuresPace() {
        TrackRecord history = new TrackRecord(List.of(event(1, DAY, 60, GOOD)), List.of());
        LocalDateTime start = DAY.plusDays(40);
        LocalDateTime asOf = start.minusDays(15);
        FeatureExtractor extractor = new FeatureExtractor();

        double fast = extractor.extract(event(2, start, List.of(new TicketSale(asOf, 70)), GOOD), asOf, history)
                .get(Feature.PACE_TO_USUAL);
        double slow = extractor.extract(event(2, start, List.of(new TicketSale(asOf, 5)), GOOD), asOf, history)
                .get(Feature.PACE_TO_USUAL);
        assertThat(fast).isPositive();
        assertThat(slow).isNegative();
    }

    /** 100 места, 30 дни продажба, равномерно продадени билети. */
    private static EventHistory event(long id, LocalDateTime startsAt, int sold, long distributor) {
        List<TicketSale> sales = new ArrayList<>();
        for (int i = 0; i < sold; i++) {
            sales.add(new TicketSale(startsAt.minusDays(30).plusHours((i + 1) * 700L / sold), 1));
        }
        return event(id, startsAt, sales, distributor);
    }

    private static EventHistory event(long id, LocalDateTime startsAt, List<TicketSale> sales, long distributor) {
        return new EventHistory(id, EventType.CONCERT, "Варна", startsAt, startsAt.minusDays(30), 100, 25,
                Set.of(distributor), sales);
    }
}
