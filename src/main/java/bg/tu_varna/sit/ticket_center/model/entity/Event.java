package bg.tu_varna.sit.ticket_center.model.entity;

import bg.tu_varna.sit.ticket_center.model.enums.EventStatus;
import bg.tu_varna.sit.ticket_center.model.enums.EventType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@Entity
@Table(name = "events")
public class Event {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "organizer_id")
    private Organizer organizer;

    private String title;

    private String description;

    @Enumerated(EnumType.STRING)
    private EventType type;

    private String city;

    private String venue;

    private String address;

    private LocalDateTime startsAt;

    private int maxTicketsPerPerson;

    @Enumerated(EnumType.STRING)
    private EventStatus status = EventStatus.ACTIVE;

    private LocalDateTime createdAt;

    /** Оптимистично заключване: пази от презаписване при едновременна редакция. */
    @Version
    private long version;

    @OneToMany(mappedBy = "event", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("price DESC, id")
    private List<SeatCategory> categories = new ArrayList<>();

    @OneToMany(mappedBy = "event", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    private List<DistributionRequest> requests = new ArrayList<>();

    public void addCategory(SeatCategory category) {
        category.setEvent(this);
        categories.add(category);
    }

    public int getCapacity() {
        return categories.stream().mapToInt(SeatCategory::getCapacity).sum();
    }

    public boolean isOnSale(LocalDateTime now) {
        return status == EventStatus.ACTIVE && startsAt.isAfter(now);
    }
}
