package bg.tu_varna.sit.ticket_center.ai;

import org.tribuo.Model;
import org.tribuo.impl.ArrayExample;
import org.tribuo.regression.Regressor;

import java.util.Map;

/** Обучен модел: от признаците на събитието предсказва крайния дял продадени места. */
public class ForecastModel {

    static final String TARGET = "fill";

    private final Model<Regressor> model;

    ForecastModel(Model<Regressor> model) {
        this.model = model;
    }

    /** Предсказан краен дял продадени места; никога не е под вече продаденото или над 1. */
    public double predict(Map<Feature, Double> features) {
        double raw = model.predict(toExample(features, Double.NaN)).getOutput().getValues()[0];
        return Math.max(features.get(Feature.FILL_NOW), Math.min(1, raw));
    }

    static ArrayExample<Regressor> toExample(Map<Feature, Double> features, double target) {
        String[] names = new String[features.size()];
        double[] values = new double[features.size()];
        int i = 0;
        for (var entry : features.entrySet()) {
            names[i] = entry.getKey().name();
            values[i++] = entry.getValue();
        }
        return new ArrayExample<>(new Regressor(TARGET, target), names, values);
    }
}
