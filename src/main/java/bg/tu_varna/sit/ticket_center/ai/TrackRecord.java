package bg.tu_varna.sit.ticket_center.ai;

import bg.tu_varna.sit.ticket_center.model.enums.EventType;

import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;

/**
 * Историята от приключили събития, от която се смятат обичайните стойности: запълняемост
 * по вид и град, цени, темп на продажбите и резултати на разпространителите.
 * Всички справки са „към дата“ и ползват само приключилите дотогава събития - иначе
 * моделът би се учил от бъдещето.
 */
public class TrackRecord {

    /** Тежест на общата стойност, за да не се вярва на 1-2 случайни резултата. */
    private static final double SMOOTHING = 4;
    private static final double DEFAULT_FILL = 0.6;
    private static final double DEFAULT_PRICE = 20;
    private static final double DEFAULT_RATING = 3.5;
    /** На колко равни части се дели срокът на продажба при кривата на темпа. */
    private static final int CURVE_STEPS = 20;

    public record RatingPoint(long distributorId, LocalDateTime createdAt, int score) {
    }

    private record Result(EventType type, String city, LocalDateTime endedAt, double fill, double price,
                          Set<Long> team, double[] curve) {
    }

    private final List<Result> results;
    private final Map<Long, List<RatingPoint>> ratings = new HashMap<>();

    public TrackRecord(Collection<EventHistory> completed, Collection<RatingPoint> ratingPoints) {
        results = completed.stream().map(TrackRecord::toResult).toList();
        ratingPoints.forEach(r -> ratings.computeIfAbsent(r.distributorId(), k -> new ArrayList<>()).add(r));
    }

    /** Обичайната запълняемост за вида събитие. */
    public double typeAverage(EventType type, LocalDateTime asOf) {
        return smoothedMean(asOf, r -> r.type() == type, Result::fill, DEFAULT_FILL);
    }

    public double typicalPrice(EventType type, LocalDateTime asOf) {
        return smoothedMean(asOf, r -> r.type() == type, Result::price, DEFAULT_PRICE);
    }

    /** С колко събитията в града се запълват над или под обичайното за вида си. */
    public double cityEffect(String city, LocalDateTime asOf) {
        Map<EventType, Double> averages = new EnumMap<>(EventType.class);
        return smoothedMean(asOf, r -> r.city().equals(city), r -> aboveUsual(r, averages, asOf), 0);
    }

    /**
     * Сила на разпространителя: с колко събитията му се запълват над или под обичайното
     * за вида си. Резултатите от същия вид събития тежат двойно.
     */
    public double strength(long distributorId, EventType type, LocalDateTime asOf) {
        Map<EventType, Double> averages = new EnumMap<>(EventType.class);
        double sum = 0;
        double weight = SMOOTHING;
        for (Result r : results) {
            if (r.endedAt().isBefore(asOf) && r.team().contains(distributorId)) {
                double w = r.type() == type ? 2 : 1;
                sum += w * aboveUsual(r, averages, asOf);
                weight += w;
            }
        }
        return sum / weight;
    }

    public double rating(long distributorId, LocalDateTime asOf) {
        double sum = DEFAULT_RATING * SMOOTHING;
        double weight = SMOOTHING;
        for (RatingPoint r : ratings.getOrDefault(distributorId, List.of())) {
            if (r.createdAt().isBefore(asOf)) {
                sum += r.score();
                weight++;
            }
        }
        return sum / weight;
    }

    /** Каква част от всички продажби обикновено е направена, след като е минала част elapsed от срока. */
    public double usualShareSold(double elapsed, LocalDateTime asOf) {
        double position = Math.max(0, Math.min(1, elapsed)) * CURVE_STEPS;
        int step = Math.min(CURVE_STEPS - 1, (int) position);
        double left = curvePoint(step, asOf);
        return left + (position - step) * (curvePoint(step + 1, asOf) - left);
    }

    private double curvePoint(int step, LocalDateTime asOf) {
        double linear = (double) step / CURVE_STEPS;
        return smoothedMean(asOf, r -> r.fill() > 0, r -> r.curve()[step], linear);
    }

    private double aboveUsual(Result r, Map<EventType, Double> averages, LocalDateTime asOf) {
        return r.fill() - averages.computeIfAbsent(r.type(), t -> typeAverage(t, asOf));
    }

    private double smoothedMean(LocalDateTime asOf, Predicate<Result> filter, ToDoubleFunction<Result> value,
                                double defaultValue) {
        double sum = defaultValue * SMOOTHING;
        double weight = SMOOTHING;
        for (Result r : results) {
            if (r.endedAt().isBefore(asOf) && filter.test(r)) {
                sum += value.applyAsDouble(r);
                weight++;
            }
        }
        return sum / weight;
    }

    private static Result toResult(EventHistory event) {
        double fill = event.finalFill();
        double[] curve = new double[CURVE_STEPS + 1];
        for (int i = 0; i <= CURVE_STEPS; i++) {
            curve[i] = fill == 0 ? 0 : event.fillAt(event.momentAt((double) i / CURVE_STEPS)) / fill;
        }
        return new Result(event.type(), event.city(), event.startsAt(), fill, event.averagePrice(),
                event.distributorIds(), curve);
    }
}
