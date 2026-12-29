package bg.tu_varna.sit.ticket_center.repository;

import bg.tu_varna.sit.ticket_center.model.entity.Event;
import bg.tu_varna.sit.ticket_center.model.enums.EventStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface EventRepository extends JpaRepository<Event, Long>, JpaSpecificationExecutor<Event> {

    @Override
    @EntityGraph(attributePaths = "organizer")
    Page<Event> findAll(Specification<Event> specification, Pageable pageable);

    /**
     * Заключва реда на събитието до края на транзакцията. Така едновременните
     * продажби и редакции на едно събитие се изпълняват една след друга.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Event e where e.id = :id")
    Optional<Event> findByIdForUpdate(Long id);

    List<Event> findAllByStatusAndStartsAtBefore(EventStatus status, LocalDateTime moment);

    List<Event> findAllByStatusAndStartsAtBetween(EventStatus status, LocalDateTime from, LocalDateTime to);

    List<Event> findAllByStatus(EventStatus status);
}
