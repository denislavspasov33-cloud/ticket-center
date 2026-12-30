package bg.tu_varna.sit.ticket_center.ai;

import bg.tu_varna.sit.ticket_center.ai.EventHistory.TicketSale;
import bg.tu_varna.sit.ticket_center.ai.TrackRecord.RatingPoint;
import bg.tu_varna.sit.ticket_center.model.enums.EventStatus;
import bg.tu_varna.sit.ticket_center.model.enums.EventType;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.*;

/** Чете от базата данните за обучение и прогнозиране. Лични данни на купувачите не се използват. */
@Repository
@RequiredArgsConstructor
public class EventHistoryDao {

    private final JdbcClient jdbc;

    public List<EventHistory> findCompleted() {
        return find("e.status = :value", EventStatus.COMPLETED.name());
    }

    public Optional<EventHistory> findById(long eventId) {
        return find("e.id = :value", eventId).stream().findFirst();
    }

    public List<RatingPoint> findRatings() {
        return jdbc.sql("SELECT distributor_id, created_at, score FROM ratings")
                .query((rs, n) -> new RatingPoint(rs.getLong("distributor_id"),
                        rs.getObject("created_at", LocalDateTime.class), rs.getInt("score")))
                .list();
    }

    private List<EventHistory> find(String condition, Object value) {
        Map<Long, List<TicketSale>> sales = new HashMap<>();
        jdbc.sql("""
                        SELECT s.event_id, s.sold_at, COUNT(*) AS cnt
                        FROM sales s JOIN events e ON e.id = s.event_id JOIN tickets t ON t.sale_id = s.id
                        WHERE %s GROUP BY s.id""".formatted(condition))
                .param("value", value)
                .query(rs -> {
                    sales.computeIfAbsent(rs.getLong("event_id"), k -> new ArrayList<>())
                            .add(new TicketSale(rs.getObject("sold_at", LocalDateTime.class), rs.getInt("cnt")));
                });

        // Екипът включва и чакащите заявки: прогнозата е за случая, в който всички поканени приемат.
        Map<Long, Set<Long>> teams = new HashMap<>();
        jdbc.sql("""
                        SELECT r.event_id, r.distributor_id FROM distribution_requests r JOIN events e ON e.id = r.event_id
                        WHERE %s AND (r.status = 'ACCEPTED' OR (r.status = 'PENDING' AND e.status = 'ACTIVE'))"""
                        .formatted(condition))
                .param("value", value)
                .query(rs -> {
                    teams.computeIfAbsent(rs.getLong("event_id"), k -> new HashSet<>())
                            .add(rs.getLong("distributor_id"));
                });

        return jdbc.sql("""
                        SELECT e.id, e.type, e.city, e.starts_at, e.created_at, SUM(c.capacity) AS capacity,
                               SUM(c.price * c.capacity) / SUM(c.capacity) AS average_price
                        FROM events e JOIN seat_categories c ON c.event_id = e.id
                        WHERE %s GROUP BY e.id ORDER BY e.starts_at, e.id""".formatted(condition))
                .param("value", value)
                .query((rs, n) -> new EventHistory(rs.getLong("id"), EventType.valueOf(rs.getString("type")),
                        rs.getString("city"), rs.getObject("starts_at", LocalDateTime.class),
                        rs.getObject("created_at", LocalDateTime.class), rs.getInt("capacity"),
                        rs.getDouble("average_price"), teams.getOrDefault(rs.getLong("id"), Set.of()),
                        sales.getOrDefault(rs.getLong("id"), List.of())))
                .list();
    }
}
