package bg.tu_varna.sit.ticket_center.repository;

import bg.tu_varna.sit.ticket_center.model.entity.Distributor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface DistributorRepository extends JpaRepository<Distributor, Long> {

    List<Distributor> findAllByOrderByCompanyName();

    List<Distributor> findAllByEnabledTrueOrderByCompanyName();

    /** Разпространителите, които са продавали за събития на даден организатор. */
    @Query("""
            select d from Distributor d
            where exists (select s.id from Sale s where s.distributor = d and s.event.organizer.id = :organizerId)
            order by d.companyName""")
    List<Distributor> findAllWithSalesForOrganizer(Long organizerId);
}
