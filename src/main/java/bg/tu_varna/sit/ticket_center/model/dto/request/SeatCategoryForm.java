package bg.tu_varna.sit.ticket_center.model.dto.request;

import bg.tu_varna.sit.ticket_center.model.validator.ValidSeatLayout;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@ValidSeatLayout
public class SeatCategoryForm {

    /** Празно за нов вид места. */
    private Long id;

    @NotBlank(message = "Въведете име")
    @Size(max = 60, message = "Най-много 60 знака")
    private String name;

    @NotNull(message = "Въведете цена")
    @DecimalMin(value = "0", message = "Цената не може да е отрицателна")
    @Digits(integer = 6, fraction = 2, message = "До два знака след запетаята")
    private BigDecimal price;

    private boolean seated;

    private Integer rowCount;

    private Integer seatsPerRow;

    /** Използва се само за места без номера. */
    private Integer capacity;
}
