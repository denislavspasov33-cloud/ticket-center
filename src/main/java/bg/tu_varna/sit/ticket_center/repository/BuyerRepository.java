package bg.tu_varna.sit.ticket_center.repository;

import bg.tu_varna.sit.ticket_center.model.entity.Buyer;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface BuyerRepository extends JpaRepository<Buyer, Long> {

    Optional<Buyer> findByEmail(String email);
}
