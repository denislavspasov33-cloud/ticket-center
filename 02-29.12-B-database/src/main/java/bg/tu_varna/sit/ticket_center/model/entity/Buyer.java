package bg.tu_varna.sit.ticket_center.model.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

/** Купувач. Разпознава се по имейл, за да важи ограничението за брой билети на лице. */
@Getter
@Setter
@Entity
@Table(name = "buyers")
public class Buyer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String fullName;

    private String email;

    private String phone;
}
