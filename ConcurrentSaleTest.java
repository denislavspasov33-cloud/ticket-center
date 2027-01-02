package bg.tu_varna.sit.ticket_center.integration;

import bg.tu_varna.sit.ticket_center.component.AppUserPrincipal;
import bg.tu_varna.sit.ticket_center.exception.BusinessRuleException;
import bg.tu_varna.sit.ticket_center.model.dto.response.EventResponse;
import bg.tu_varna.sit.ticket_center.support.IntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import java.util.function.IntConsumer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Едновременни продажби")
class ConcurrentSaleTest extends IntegrationTest {

    private static final int THREADS = 8;

    private AppUserPrincipal first;
    private AppUserPrincipal second;
    private EventResponse event;

    @BeforeEach
    void setUp() {
        first = createDistributor("first");
        second = createDistributor("second");
        event = createEvent(createOrganizer("owner"), first, second);
    }

    @Test
    @DisplayName("Осем опита за едно и също място дават точно един билет")
    void sameSeatIsSoldOnce() throws Exception {
        int succeeded = runTogether(i -> sell(event, i % 2 == 0 ? first : second, "buyer" + i + "@example.com", 1, 1));
        assertThat(succeeded).isEqualTo(1);
        assertThat(count("tickets")).isEqualTo(1);
        assertThat(count("sales")).isEqualTo(1);
    }

    @Test
    @DisplayName("Ограничението от 4 билета на човек не се заобикаля с едновременни покупки")
    void limitHoldsUnderConcurrency() throws Exception {
        int succeeded = runTogether(i -> sell(event, i % 2 == 0 ? first : second, "one@example.com", 1, i + 1));
        assertThat(succeeded).isEqualTo(4);
        assertThat(count("tickets")).isEqualTo(4);
    }

    @Test
    @DisplayName("Базата сама отказва второ издаване на същото място")
    void databaseRejectsDuplicateSeat() {
        sell(event, first, "a@example.com", 1, 1);
        assertThatThrownBy(() -> jdbc.update("""
                insert into tickets (sale_id, seat_category_id, seat_row, seat_number, price, code)
                select sale_id, seat_category_id, seat_row, seat_number, price, 'ДРУГ' from tickets"""))
                .isInstanceOf(DataIntegrityViolationException.class).hasMessageContaining("uq_ticket_seat");
    }

    /** Пуска действието в няколко нишки едновременно и връща колко са успели. */
    private int runTogether(IntConsumer action) throws Exception {
        CyclicBarrier start = new CyclicBarrier(THREADS);
        try (ExecutorService pool = Executors.newFixedThreadPool(THREADS)) {
            List<Future<Boolean>> results = new ArrayList<>();
            for (int i = 0; i < THREADS; i++) {
                int index = i;
                results.add(pool.submit(() -> {
                    start.await();
                    try {
                        action.accept(index);
                        return true;
                    } catch (BusinessRuleException e) {
                        return false;
                    }
                }));
            }
            int succeeded = 0;
            for (Future<Boolean> result : results) {
                succeeded += result.get(30, TimeUnit.SECONDS) ? 1 : 0;
            }
            return succeeded;
        }
    }

    private int count(String table) {
        return jdbc.queryForObject("select count(*) from " + table, Integer.class);
    }
}
