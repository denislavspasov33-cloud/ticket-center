package bg.tu_varna.sit.ticket_center.ai;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.tribuo.MutableDataset;
import org.tribuo.common.tree.RandomForestTrainer;
import org.tribuo.provenance.SimpleDataSourceProvenance;
import org.tribuo.regression.RegressionFactory;
import org.tribuo.regression.Regressor;
import org.tribuo.regression.ensemble.AveragingCombiner;
import org.tribuo.regression.rtree.CARTRegressionTrainer;
import org.tribuo.regression.rtree.impurity.MeanSquaredError;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.*;
import java.util.function.ToDoubleFunction;

/** Обучава и оценява модела за крайната запълняемост: случайна гора от 60 дървета (Tribuo). */
@Component
@RequiredArgsConstructor
public class ForecastTrainer {

    /** Моментите преди събитието, в които се „снима“ състоянието на продажбите. */
    static final int[] SNAPSHOT_DAYS = {45, 30, 21, 14, 10, 7, 5, 3, 1};
    private static final double TRAIN_SHARE = 0.8;
    private static final int TREES = 60;
    private static final long SEED = 42;

    private final FeatureExtractor featureExtractor;
    private final Clock clock;

    public record Result(ForecastModel model, ModelQuality quality) {
    }

    record Example(Map<Feature, Double> features, double target, int daysLeft) {
    }

    public Result train(List<EventHistory> completed, TrackRecord history) {
        List<EventHistory> events = completed.stream()
                .sorted(Comparator.comparing(EventHistory::startsAt)).toList();
        // Делим по време: моделът се учи от по-старите събития и се проверява с по-новите.
        int trainEnd = (int) (events.size() * TRAIN_SHARE);
        List<Example> train = examples(events.subList(0, trainEnd), history);
        List<Example> test = examples(events.subList(trainEnd, events.size()), history);
        ModelQuality quality = evaluate(fit(train), test, events.size() - trainEnd);

        // За реална работа моделът се обучава отново с всички приключили събития.
        List<Example> all = new ArrayList<>(train);
        all.addAll(test);
        return new Result(fit(all), quality);
    }

    private ForecastModel fit(List<Example> examples) {
        var tree = new CARTRegressionTrainer(10, 4f, 0f, 0.4f, false, new MeanSquaredError(), SEED);
        var forest = new RandomForestTrainer<>(tree, new AveragingCombiner(), TREES, SEED);
        RegressionFactory factory = new RegressionFactory();
        MutableDataset<Regressor> dataset = new MutableDataset<>(
                new SimpleDataSourceProvenance("Приключили събития", OffsetDateTime.now(clock), factory), factory);
        examples.forEach(e -> dataset.add(ForecastModel.toExample(e.features(), e.target())));
        return new ForecastModel(forest.train(dataset));
    }

    private List<Example> examples(List<EventHistory> events, TrackRecord history) {
        List<Example> examples = new ArrayList<>();
        for (EventHistory event : events) {
            double target = event.finalFill();
            for (int days : SNAPSHOT_DAYS) {
                LocalDateTime moment = event.startsAt().minusDays(days);
                if (moment.isAfter(event.salesStart())) {
                    examples.add(new Example(featureExtractor.extract(event, moment, history), target, days));
                }
            }
            // Началото на продажбите - нужно е за прогнозите на току-що създадени събития.
            examples.add(new Example(featureExtractor.extract(event, event.salesStart(), history), target, 0));
        }
        return examples;
    }

    /** Мери грешката върху по-новите събития, които не са участвали в обучението. */
    private ModelQuality evaluate(ForecastModel model, List<Example> test, int testEvents) {
        ToDoubleFunction<Example> prediction = e -> model.predict(e.features());
        double mean = test.stream().mapToDouble(Example::target).average().orElse(0);
        double squaredError = test.stream()
                .mapToDouble(e -> Math.pow(prediction.applyAsDouble(e) - e.target(), 2)).sum();
        double variance = test.stream().mapToDouble(e -> Math.pow(mean - e.target(), 2)).sum();

        List<ModelQuality.HorizonError> horizons = new ArrayList<>();
        for (int days : new int[]{30, 14, 7, 3, 1}) {
            List<Example> subset = test.stream().filter(e -> e.daysLeft() == days).toList();
            if (!subset.isEmpty()) {
                horizons.add(new ModelQuality.HorizonError(days,
                        percent(meanAbsoluteError(subset, prediction)),
                        percent(meanAbsoluteError(subset, ForecastTrainer::baseline))));
            }
        }
        return new ModelQuality(LocalDateTime.now(clock), testEvents, percent(meanAbsoluteError(test, prediction)),
                percent(Math.sqrt(squaredError / test.size())), variance == 0 ? 0 : 1 - squaredError / variance,
                percent(meanAbsoluteError(test, ForecastTrainer::baseline)), horizons);
    }

    /** Базово предположение без модел: обичайното за вида, но поне вече продаденото. */
    private static double baseline(Example example) {
        return Math.max(example.features().get(Feature.TYPE_AVERAGE), example.features().get(Feature.FILL_NOW));
    }

    private static double meanAbsoluteError(List<Example> examples, ToDoubleFunction<Example> prediction) {
        return examples.stream()
                .mapToDouble(e -> Math.abs(prediction.applyAsDouble(e) - e.target())).average().orElse(0);
    }

    private static double percent(double share) {
        return share * 100;
    }
}
