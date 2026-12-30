package bg.tu_varna.sit.ticket_center.ai;

/** Признаците, които моделът получава за едно събитие към даден момент. */
public enum Feature {
    TYPE_AVERAGE,
    PRICE_TO_TYPE,
    WEEKEND,
    WEEKEND_CONFERENCE,
    SUMMER,
    CITY_EFFECT,
    LOG_CAPACITY,
    TEAM_SIZE,
    TEAM_BEST_STRENGTH,
    TEAM_TOTAL_STRENGTH,
    TEAM_RATING,
    DAYS_LEFT,
    ELAPSED,
    FILL_NOW,
    LAST_WEEK_FILL,
    PACE_TO_USUAL
}
