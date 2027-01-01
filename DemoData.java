package bg.tu_varna.sit.ticket_center.demo;

import bg.tu_varna.sit.ticket_center.ai.EventHistory;
import bg.tu_varna.sit.ticket_center.ai.TrackRecord;
import bg.tu_varna.sit.ticket_center.model.enums.EventStatus;
import bg.tu_varna.sit.ticket_center.model.enums.EventType;
import bg.tu_varna.sit.ticket_center.model.enums.RequestStatus;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/** Измислени данни за демонстрация. Индексите сочат към съответните списъци. */
public record DemoData(List<Client> organizers, List<Client> distributors, List<Buyer> buyers, List<Event> events) {

    public record Client(String fullName, String companyName, String city, String description, double honorarium) {
    }

    public record Buyer(String fullName, String email, String phone) {
    }

    public record Category(String name, double price, boolean seated, int rows, int perRow, int capacity) {
    }

    public record Assignment(int distributor, RequestStatus status) {
    }

    public record Seat(int category, Integer row, Integer number) {
    }

    public record Sale(int distributor, int buyer, LocalDateTime soldAt, List<Seat> seats) {
    }

    public record Rating(int distributor, int score, String comment, LocalDateTime createdAt) {
    }

    public record Event(int organizer, String title, String description, EventType type, String city, String venue,
                        LocalDateTime createdAt, LocalDateTime startsAt, int maxPerPerson, EventStatus status,
                        List<Category> categories, List<Assignment> assignments, List<Sale> sales,
                        List<Rating> ratings) {

        int capacity() {
            return categories.stream().mapToInt(Category::capacity).sum();
        }

        /** Същите данни във вида, в който ги чете моделът за прогнози. */
        public EventHistory toHistory(long id) {
            double value = categories.stream().mapToDouble(c -> c.price() * c.capacity()).sum();
            return new EventHistory(id, type, city, startsAt, createdAt, capacity(), value / capacity(),
                    assignments.stream().filter(a -> a.status() == RequestStatus.ACCEPTED)
                            .map(a -> (long) a.distributor()).collect(Collectors.toSet()),
                    sales.stream().map(s -> new EventHistory.TicketSale(s.soldAt(), s.seats().size())).toList());
        }
    }

    public List<TrackRecord.RatingPoint> ratingPoints() {
        return events.stream().flatMap(e -> e.ratings().stream())
                .map(r -> new TrackRecord.RatingPoint(r.distributor(), r.createdAt(), r.score())).toList();
    }
}
