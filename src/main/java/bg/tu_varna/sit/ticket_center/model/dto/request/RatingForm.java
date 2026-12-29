package bg.tu_varna.sit.ticket_center.model.dto.request;

import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RatingForm {

    @NotNull(message = "Изберете оценка")
    @Min(value = 1, message = "Оценката е от 1 до 5")
    @Max(value = 5, message = "Оценката е от 1 до 5")
    private Integer score;

    @Size(max = 500, message = "Най-много 500 знака")
    private String comment;
}
