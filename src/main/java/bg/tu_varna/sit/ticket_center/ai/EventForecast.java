package bg.tu_varna.sit.ticket_center.ai;

import java.math.BigDecimal;

/**
 * Прогноза за едно събитие.
 *
 * @param typicalError средната грешка на модела, в брой места за това събитие
 */
public record EventForecast(
        Long eventId,
        int capacity,
        long soldNow,
        long predictedTickets,
        int predictedPercent,
        long typicalError,
        BigDecimal predictedRevenue,
        Outlook outlook) {

    public enum Outlook {
        STRONG("Очаква се силна продажба"),
        MODERATE("Очаква се средна продажба"),
        WEAK("Риск от много непродадени билети");

        private final String label;

        Outlook(String label) {
            this.label = label;
        }

        public String getLabel() {
            return label;
        }

        static Outlook of(double fill) {
            return fill >= 0.75 ? STRONG : fill >= 0.5 ? MODERATE : WEAK;
        }
    }
}
