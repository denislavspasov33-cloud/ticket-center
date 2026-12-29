package bg.tu_varna.sit.ticket_center.model.entity;

import jakarta.persistence.MappedSuperclass;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/** Общите профилни характеристики на организаторите и разпространителите. */
@Getter
@Setter
@MappedSuperclass
public abstract class Client extends User {

    private String companyName;

    private String eik;

    private String city;

    private String description;

    /** Хонорар като процент от стойността на продадените билети. */
    private BigDecimal honorariumPercent;
}
