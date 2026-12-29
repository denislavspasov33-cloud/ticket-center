package bg.tu_varna.sit.ticket_center.model.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@Entity
@Table(name = "seat_categories")
public class SeatCategory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "event_id")
    private Event event;

    private String name;

    private BigDecimal price;

    /** true - номерирани места (ред и място); false - само общ брой, напр. правостоящи. */
    private boolean seated;

    private Integer rowCount;

    private Integer seatsPerRow;

    private int capacity;

    public void useNumberedSeats(int rows, int perRow) {
        seated = true;
        rowCount = rows;
        seatsPerRow = perRow;
        capacity = rows * perRow;
    }

    public void useGeneralAdmission(int places) {
        seated = false;
        rowCount = null;
        seatsPerRow = null;
        capacity = places;
    }

    public boolean hasSeat(int row, int seat) {
        return seated && row >= 1 && row <= rowCount && seat >= 1 && seat <= seatsPerRow;
    }
}
