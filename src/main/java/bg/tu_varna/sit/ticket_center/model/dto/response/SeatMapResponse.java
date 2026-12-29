package bg.tu_varna.sit.ticket_center.model.dto.response;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

/** Свободни и заети места за формуляра за закупуване. */
public record SeatMapResponse(Long eventId, int maxTicketsPerPerson, List<CategorySeats> categories) {

    /** Заетите места са във вида „ред:място“. */
    public record CategorySeats(Long id, String name, BigDecimal price, boolean seated,
                                Integer rowCount, Integer seatsPerRow, long free, Set<String> taken) {

        public boolean isTaken(int row, int seat) {
            return taken.contains(row + ":" + seat);
        }
    }
}
