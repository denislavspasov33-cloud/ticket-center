package bg.tu_varna.sit.ticket_center.model.dto.response;

/** Среден рейтинг и брой оценки; average е null, ако още няма оценки. */
public record RatingSummary(Double average, long count) {

    public static final RatingSummary NONE = new RatingSummary(null, 0);
}
