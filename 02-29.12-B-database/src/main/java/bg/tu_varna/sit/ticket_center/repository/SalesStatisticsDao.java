package bg.tu_varna.sit.ticket_center.repository;

import bg.tu_varna.sit.ticket_center.model.enums.EventType;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** DAO с обобщаващи SQL заявки за продажбите - за справките, списъците и известията. */
@Repository
@RequiredArgsConstructor
public class SalesStatisticsDao {

    public record EventSales(long tickets, BigDecimal revenue, BigDecimal honorarium) {
        public static final EventSales NONE = new EventSales(0, BigDecimal.ZERO, BigDecimal.ZERO);
    }

    public record DistributorTypeSales(long distributorId, EventType type, long events, long tickets,
                                       BigDecimal revenue, BigDecimal honorarium) {
    }

    private static final String TICKETS_PER_SALE =
            "(SELECT sale_id, COUNT(*) AS cnt FROM tickets GROUP BY sale_id)";

    private final JdbcClient jdbc;

    /** Продажби по събития; при подаден distributorId - само неговите. */
    public Map<Long, EventSales> salesByEvent(Collection<Long> eventIds, Long distributorId) {
        Map<Long, EventSales> result = new HashMap<>();
        if (eventIds.isEmpty()) {
            return result;
        }
        jdbc.sql("""
                        SELECT s.event_id, SUM(tc.cnt) AS tickets, SUM(s.total_amount) AS revenue,
                               SUM(s.honorarium_amount) AS honorarium
                        FROM sales s
                        JOIN (SELECT t.sale_id, COUNT(*) AS cnt FROM tickets t JOIN sales x ON x.id = t.sale_id
                              WHERE x.event_id IN (:eventIds) GROUP BY t.sale_id) tc ON tc.sale_id = s.id
                        WHERE s.event_id IN (:eventIds)
                          AND (CAST(:distributorId AS BIGINT) IS NULL OR s.distributor_id = :distributorId)
                        GROUP BY s.event_id""")
                .param("eventIds", eventIds)
                .param("distributorId", distributorId)
                .query(rs -> {
                    result.put(rs.getLong("event_id"), new EventSales(rs.getLong("tickets"),
                            rs.getBigDecimal("revenue"), rs.getBigDecimal("honorarium")));
                });
        return result;
    }

    public Map<Long, Long> ticketsByCategory(long eventId) {
        return countMap("""
                SELECT t.seat_category_id AS id, COUNT(*) AS cnt
                FROM tickets t JOIN sales s ON s.id = t.sale_id
                WHERE s.event_id = :eventId GROUP BY t.seat_category_id""", eventId);
    }

    public Map<Long, Long> ticketsByDistributor(long eventId) {
        return countMap("""
                SELECT s.distributor_id AS id, COUNT(*) AS cnt
                FROM tickets t JOIN sales s ON s.id = t.sale_id
                WHERE s.event_id = :eventId GROUP BY s.distributor_id""", eventId);
    }

    public long ticketsSoldSince(long eventId, LocalDateTime since) {
        return jdbc.sql("""
                        SELECT COUNT(*) FROM tickets t JOIN sales s ON s.id = t.sale_id
                        WHERE s.event_id = :eventId AND s.sold_at > :since""")
                .param("eventId", eventId)
                .param("since", since)
                .query(Long.class).single();
    }

    /**
     * Продажби в периода [from, to) по разпространител и вид събитие, без отменените събития.
     * Незададен organizerId или distributorId означава „всички“.
     */
    public List<DistributorTypeSales> salesByDistributorAndType(LocalDateTime from, LocalDateTime to,
                                                                Long organizerId, Long distributorId) {
        return jdbc.sql("""
                        SELECT s.distributor_id, e.type, COUNT(DISTINCT e.id) AS events, SUM(tc.cnt) AS tickets,
                               SUM(s.total_amount) AS revenue, SUM(s.honorarium_amount) AS honorarium
                        FROM sales s
                        JOIN events e ON e.id = s.event_id
                        JOIN %s tc ON tc.sale_id = s.id
                        WHERE s.sold_at >= :from AND s.sold_at < :to
                          AND e.status <> 'CANCELLED'
                          AND (CAST(:organizerId AS BIGINT) IS NULL OR e.organizer_id = :organizerId)
                          AND (CAST(:distributorId AS BIGINT) IS NULL OR s.distributor_id = :distributorId)
                        GROUP BY s.distributor_id, e.type
                        ORDER BY s.distributor_id, tickets DESC""".formatted(TICKETS_PER_SALE))
                .param("from", from)
                .param("to", to)
                .param("organizerId", organizerId)
                .param("distributorId", distributorId)
                .query((rs, n) -> new DistributorTypeSales(rs.getLong("distributor_id"),
                        EventType.valueOf(rs.getString("type")), rs.getLong("events"), rs.getLong("tickets"),
                        rs.getBigDecimal("revenue"), rs.getBigDecimal("honorarium")))
                .list();
    }

    private Map<Long, Long> countMap(String sql, long eventId) {
        Map<Long, Long> result = new HashMap<>();
        jdbc.sql(sql).param("eventId", eventId)
                .query(rs -> {
                    result.put(rs.getLong("id"), rs.getLong("cnt"));
                });
        return result;
    }
}
