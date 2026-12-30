package bg.tu_varna.sit.ticket_center.ai;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Качество на модела върху събития, които не е виждал при обучението.
 * Грешките са в проценти от местата (процентни пунктове).
 */
public record ModelQuality(
        LocalDateTime trainedAt,
        int testEvents,
        double meanAbsoluteError,
        double rootMeanSquaredError,
        double r2,
        double baselineError,
        List<HorizonError> errorByDaysLeft) {

    /** Средна грешка според това колко дни остават до събитието. */
    public record HorizonError(int daysLeft, double modelError, double baselineError) {
    }
}
