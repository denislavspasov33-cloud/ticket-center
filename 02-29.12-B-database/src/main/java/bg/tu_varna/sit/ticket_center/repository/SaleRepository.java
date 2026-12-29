package bg.tu_varna.sit.ticket_center.repository;

import bg.tu_varna.sit.ticket_center.model.dto.response.SaleSummaryResponse;
import bg.tu_varna.sit.ticket_center.model.entity.Sale;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface SaleRepository extends JpaRepository<Sale, Long> {

    /** Списък с продажби; -1 в някой от параметрите означава „без ограничение“. */
    @Query("""
            select new bg.tu_varna.sit.ticket_center.model.dto.response.SaleSummaryResponse(
                s.id, s.soldAt, e.id, e.title, d.companyName, b.fullName, b.email,
                (select count(t) from Ticket t where t.sale = s), s.totalAmount)
            from Sale s join s.event e join s.distributor d join s.buyer b
            where (:organizerId = -1L or e.organizer.id = :organizerId)
              and (:distributorId = -1L or d.id = :distributorId)
              and (:eventId = -1L or e.id = :eventId)
            order by s.soldAt desc, s.id desc""")
    Page<SaleSummaryResponse> search(long organizerId, long distributorId, long eventId, Pageable pageable);
}
