package bg.tu_varna.sit.ticket_center.model.entity;

import bg.tu_varna.sit.ticket_center.model.enums.Role;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Базов потребител. Самият клас представя администратор, а клиентите
 * (организатор и разпространител) го наследяват и добавят профилни данни.
 */
@Getter
@Setter
@Entity
@Table(name = "users")
@Inheritance(strategy = InheritanceType.JOINED)
@DiscriminatorColumn(name = "role")
@DiscriminatorValue("ADMIN")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String username;

    private String passwordHash;

    private String fullName;

    private String email;

    private String phone;

    private boolean enabled = true;

    private LocalDateTime createdAt;

    public Role getRole() {
        return Role.ADMIN;
    }
}
