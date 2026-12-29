package bg.tu_varna.sit.ticket_center.repository;

import bg.tu_varna.sit.ticket_center.model.entity.Ticket;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface TicketRepository extends JpaRepository<Ticket, Long> {

    interface TakenSeat {
        Long getCategoryId();

        Integer getSeatRow();

        Integer getSeatNumber();
    }

    @Query("""
            select t.category.id as categoryId, t.seatRow as seatRow, t.seatNumber as seatNumber
            from Ticket t where t.category.event.id = :eventId and t.seatRow is not null""")
    List<TakenSeat> findTakenSeats(Long eventId);

    @Query("select count(t) from Ticket t where t.sale.event.id = :eventId and t.sale.buyer.id = :buyerId")
    long countByEventAndBuyer(Long eventId, Long buyerId);

    long countByCategoryId(Long categoryId);
}
