package bg.tu_varna.sit.ticket_center.repository;

import bg.tu_varna.sit.ticket_center.model.entity.Rating;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface RatingRepository extends JpaRepository<Rating, Long> {

    interface DistributorAverage {
        Long getDistributorId();

        Double getAverage();

        long getCount();
    }

    Optional<Rating> findByEventIdAndDistributorId(Long eventId, Long distributorId);

    List<Rating> findAllByEventId(Long eventId);

    @EntityGraph(attributePaths = {"event", "event.organizer"})
    List<Rating> findTop20ByDistributorIdOrderByCreatedAtDesc(Long distributorId);

    @Query("""
            select r.distributor.id as distributorId, avg(r.score) as average, count(r) as count
            from Rating r where r.distributor.id in :distributorIds group by r.distributor.id""")
    List<DistributorAverage> averageFor(Collection<Long> distributorIds);
}
