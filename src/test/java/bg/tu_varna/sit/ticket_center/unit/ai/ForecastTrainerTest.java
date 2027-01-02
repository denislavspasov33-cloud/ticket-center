package bg.tu_varna.sit.ticket_center.unit.ai;

import bg.tu_varna.sit.ticket_center.ai.*;
import bg.tu_varna.sit.ticket_center.demo.DemoData;
import bg.tu_varna.sit.ticket_center.demo.DemoDataGenerator;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Модел за прогнози")
class ForecastTrainerTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2027, 1, 4, 12, 0);

    private static ForecastTrainer.Result result;

    @BeforeAll
    static void train() {
        DemoData data = new DemoDataGenerator(7, NOW).generate(260);
        List<EventHistory> completed = new ArrayList<>();
        for (int i = 0; i < 260; i++) {
            completed.add(data.events().get(i).toHistory(i));
        }
        TrackRecord history = new TrackRecord(completed, data.ratingPoints());
        Clock clock = Clock.fixed(NOW.toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
        result = new ForecastTrainer(new FeatureExtractor(), clock).train(completed, history);
    }

    @Test
    @DisplayName("Греши поне с 25 % по-малко от предположението без модел")
    void beatsBaseline() {
        ModelQuality quality = result.quality();
        assertThat(quality.meanAbsoluteError()).isLessThan(quality.baselineError() * 0.75);
        assertThat(quality.r2()).isGreaterThan(0.4);
    }
}
