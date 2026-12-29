package bg.tu_varna.sit.ticket_center.model.entity;

import bg.tu_varna.sit.ticket_center.model.enums.Role;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;

@Entity
@Table(name = "distributors")
@PrimaryKeyJoinColumn(name = "user_id")
@DiscriminatorValue("DISTRIBUTOR")
public class Distributor extends Client {

    @Override
    public Role getRole() {
        return Role.DISTRIBUTOR;
    }
}
