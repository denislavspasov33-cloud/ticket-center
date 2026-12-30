package bg.tu_varna.sit.ticket_center.ai;

import bg.tu_varna.sit.ticket_center.model.enums.EventType;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

/** Данните за едно събитие, от които се извличат признаците за модела. */
public record EventHistory(long id, EventType type, String city, LocalDateTime startsAt, LocalDateTime salesStart,
                           int capacity, double averagePrice, Set<Long> distributorIds, List<TicketSale> sales) {

    public record TicketSale(LocalDateTime soldAt, int tickets) {
    }

    /** Дял на продадените места към даден момент (0..1). */
    public double fillAt(LocalDateTime moment) {
        long sold = sales.stream().filter(s -> !s.soldAt().isAfter(moment)).mapToLong(TicketSale::tickets).sum();
        return Math.min(1, (double) sold / capacity);
    }

    /** Крайната запълняемост - стойността, която моделът се учи да предсказва. */
    public double finalFill() {
        return fillAt(startsAt);
    }

    /** Каква част от срока за продажба е изминала (0..1). */
    public double elapsedAt(LocalDateTime moment) {
        double total = Math.max(1, Duration.between(salesStart, startsAt).toMinutes());
        return Math.max(0, Math.min(1, Duration.between(salesStart, moment).toMinutes() / total));
    }

    /** Моментът, в който е изминала част elapsed от срока за продажба. */
    public LocalDateTime momentAt(double elapsed) {
        return salesStart.plusMinutes(Math.round(Duration.between(salesStart, startsAt).toMinutes() * elapsed));
    }
}
