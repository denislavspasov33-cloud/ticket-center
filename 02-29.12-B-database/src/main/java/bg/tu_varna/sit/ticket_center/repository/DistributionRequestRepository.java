package bg.tu_varna.sit.ticket_center.repository;

import bg.tu_varna.sit.ticket_center.model.entity.DistributionRequest;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface DistributionRequestRepository extends JpaRepository<DistributionRequest, Long> {

    Optional<DistributionRequest> findByEventIdAndDistributorId(Long eventId, Long distributorId);

    @EntityGraph(attributePaths = {"event", "event.organizer", "distributor"})
    List<DistributionRequest> findAllByDistributorIdOrderByCreatedAtDesc(Long distributorId);

    @Query("select r.event.id from DistributionRequest r where r.id = :id and r.distributor.id = :distributorId")
    Optional<Long> findEventId(Long id, Long distributorId);
}
