package bg.tu_varna.sit.ticket_center.ai;

import bg.tu_varna.sit.ticket_center.model.enums.EventType;
import org.springframework.stereotype.Component;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.EnumMap;
import java.util.Map;

/** Превръща едно събитие към даден момент в числови признаци за модела. */
@Component
public class FeatureExtractor {

    /** Преди да е минала толкова от срока, темпът още не казва нищо. */
    private static final double MIN_ELAPSED_FOR_PACE = 0.05;
    private static final double MAX_PACE = 2.5;

    public Map<Feature, Double> extract(EventHistory event, LocalDateTime asOf, TrackRecord history) {
        Map<Feature, Double> features = new EnumMap<>(Feature.class);
        double typeAverage = history.typeAverage(event.type(), asOf);

        features.put(Feature.TYPE_AVERAGE, typeAverage);
        features.put(Feature.PRICE_TO_TYPE,
                Math.log((event.averagePrice() + 1) / (history.typicalPrice(event.type(), asOf) + 1)));
        addDate(features, event);
        features.put(Feature.CITY_EFFECT, history.cityEffect(event.city(), asOf));
        features.put(Feature.LOG_CAPACITY, Math.log(event.capacity()));
        addTeam(features, event, asOf, history);
        addPace(features, event, asOf, history, typeAverage);
        return features;
    }

    private void addDate(Map<Feature, Double> features, EventHistory event) {
        DayOfWeek day = event.startsAt().getDayOfWeek();
        boolean weekend = day == DayOfWeek.FRIDAY || day == DayOfWeek.SATURDAY || day == DayOfWeek.SUNDAY;
        int month = event.startsAt().getMonthValue();
        features.put(Feature.WEEKEND, flag(weekend));
        // Конференциите се посещават в работни дни, за останалите събития е обратното.
        features.put(Feature.WEEKEND_CONFERENCE, flag(weekend && event.type() == EventType.CONFERENCE));
        features.put(Feature.SUMMER, flag(month >= 6 && month <= 8));
    }

    private void addTeam(Map<Feature, Double> features, EventHistory event, LocalDateTime asOf, TrackRecord history) {
        var ids = event.distributorIds();
        double[] strengths = ids.stream().mapToDouble(id -> history.strength(id, event.type(), asOf)).toArray();
        double best = strengths.length == 0 ? 0 : Double.NEGATIVE_INFINITY;
        double total = 0;
        for (double strength : strengths) {
            best = Math.max(best, strength);
            total += strength;
        }
        features.put(Feature.TEAM_SIZE, (double) ids.size());
        features.put(Feature.TEAM_BEST_STRENGTH, best);
        features.put(Feature.TEAM_TOTAL_STRENGTH, total);
        features.put(Feature.TEAM_RATING,
                ids.stream().mapToDouble(id -> history.rating(id, asOf)).average().orElse(3.5));
    }

    private void addPace(Map<Feature, Double> features, EventHistory event, LocalDateTime asOf, TrackRecord history,
                         double typeAverage) {
        double elapsed = event.elapsedAt(asOf);
        double fill = event.fillAt(asOf);
        features.put(Feature.DAYS_LEFT, Math.max(0, Duration.between(asOf, event.startsAt()).toHours() / 24.0));
        features.put(Feature.ELAPSED, elapsed);
        features.put(Feature.FILL_NOW, fill);
        features.put(Feature.LAST_WEEK_FILL, fill - event.fillAt(asOf.minusDays(7)));

        // Разликата от обичайния темп, претеглена с изминалото време: в началото е почти 0,
        // към края показва пряко с колко събитието изпреварва или изостава.
        double pace = 0;
        if (elapsed >= MIN_ELAPSED_FOR_PACE) {
            double projected = Math.min(MAX_PACE, fill / history.usualShareSold(elapsed, asOf));
            pace = elapsed * (projected - typeAverage);
        }
        features.put(Feature.PACE_TO_USUAL, pace);
    }

    private static double flag(boolean value) {
        return value ? 1 : 0;
    }
}
