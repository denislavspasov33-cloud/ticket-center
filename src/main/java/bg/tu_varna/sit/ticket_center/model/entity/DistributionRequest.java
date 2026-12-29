package bg.tu_varna.sit.ticket_center.model.entity;

import bg.tu_varna.sit.ticket_center.model.enums.RequestStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Заявка от организатор към разпространител да продава билети за дадено събитие. */
@Getter
@Setter
@Entity
@Table(name = "distribution_requests")
public class DistributionRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "event_id")
    private Event event;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "distributor_id")
    private Distributor distributor;

    @Enumerated(EnumType.STRING)
    private RequestStatus status = RequestStatus.PENDING;

    /** Хонорарът към момента на заявката - по-късна промяна в профила не го засяга. */
    private BigDecimal honorariumPercent;

    private LocalDateTime createdAt;

    private LocalDateTime respondedAt;
}
