package bg.tu_varna.sit.ticket_center.ai;

import bg.tu_varna.sit.ticket_center.component.AccessPolicy;
import bg.tu_varna.sit.ticket_center.component.AppUserPrincipal;
import bg.tu_varna.sit.ticket_center.configuration.AppProperties;
import bg.tu_varna.sit.ticket_center.exception.BusinessRuleException;
import bg.tu_varna.sit.ticket_center.exception.ResourceNotFoundException;
import bg.tu_varna.sit.ticket_center.model.entity.Event;
import bg.tu_varna.sit.ticket_center.model.entity.SeatCategory;
import bg.tu_varna.sit.ticket_center.repository.EventRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.*;

/** AI функционалността: прогноза колко билета ще са продадени до началото на събитието. */
@Log4j2
@Service
@RequiredArgsConstructor
public class SalesForecastService {

    private final EventHistoryDao historyDao;
    private final FeatureExtractor featureExtractor;
    private final ForecastTrainer trainer;
    private final EventRepository eventRepository;
    private final AccessPolicy accessPolicy;
    private final AppProperties properties;
    private final Clock clock;

    /** Смяната на модела е атомарна - прогнозите продължават да работят и докато се обучава нов. */
    private volatile Trained trained;
    private volatile boolean training;

    private record Trained(ForecastModel model, ModelQuality quality, TrackRecord history) {
    }

    @EventListener(ApplicationReadyEvent.class)
    public void trainOnStartup() {
        train();
    }

    /** Обучава модела от приключилите събития. Връща false, ако още няма достатъчно данни. */
    public synchronized boolean train() {
        training = true;
        try {
            return trainFromHistory();
        } finally {
            training = false;
        }
    }

    private boolean trainFromHistory() {
        List<EventHistory> completed = historyDao.findCompleted();
        int required = properties.forecast().minCompletedEvents();
        if (completed.size() < required) {
            log.info("Прогнозите са изключени: има {} приключили събития от нужни {}", completed.size(), required);
            return false;
        }
        long start = System.nanoTime();
        TrackRecord history = new TrackRecord(completed, historyDao.findRatings());
        ForecastTrainer.Result result = trainer.train(completed, history);
        trained = new Trained(result.model(), result.quality(), history);
        ModelQuality q = result.quality();
        log.info("Обучен модел от {} събития за {} ms: MAE {} п.п. (без модел {}), RMSE {} п.п., R2 {}",
                completed.size(), (System.nanoTime() - start) / 1_000_000,
                "%.1f".formatted(q.meanAbsoluteError()), "%.1f".formatted(q.baselineError()),
                "%.1f".formatted(q.rootMeanSquaredError()), "%.2f".formatted(q.r2()));
        return true;
    }

    public boolean isTraining() {
        return training;
    }

    public Optional<ModelQuality> quality() {
        return Optional.ofNullable(trained).map(Trained::quality);
    }

    /** Прогноза за събитие в продажба; празна, ако моделът не е обучен или събитието е приключило. */
    @Transactional(readOnly = true)
    public Optional<EventForecast> forecast(Long eventId, AppUserPrincipal actor) {
        Event event = findVisible(eventId, actor);
        Trained current = trained;
        LocalDateTime now = LocalDateTime.now(clock);
        if (current == null || !event.isOnSale(now)) {
            return Optional.empty();
        }
        EventHistory state = historyDao.findById(eventId).orElseThrow();
        Map<Feature, Double> features = featureExtractor.extract(state, now, current.history());
        double fill = current.model().predict(features);
        long soldNow = Math.round(state.fillAt(now) * state.capacity());
        long typicalError = Math.round(current.quality().meanAbsoluteError() / 100 * state.capacity());
        return Optional.of(new EventForecast(eventId, state.capacity(), soldNow,
                Math.round(fill * state.capacity()), (int) Math.round(fill * 100), typicalError,
                money(fill * potentialRevenue(event)), EventForecast.Outlook.of(fill)));
    }

    private Event findVisible(Long eventId, AppUserPrincipal actor) {
        if (actor.isDistributor()) {
            throw new BusinessRuleException("Прогнозите са достъпни за организатора на събитието.");
        }
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new ResourceNotFoundException("Няма такова събитие"));
        accessPolicy.requireCanView(event, actor);
        return event;
    }

    private static double potentialRevenue(Event event) {
        return event.getCategories().stream()
                .mapToDouble((SeatCategory c) -> c.getPrice().doubleValue() * c.getCapacity()).sum();
    }

    private static BigDecimal money(double amount) {
        return BigDecimal.valueOf(amount).setScale(2, RoundingMode.HALF_UP);
    }
}
