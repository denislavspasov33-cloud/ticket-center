package bg.tu_varna.sit.ticket_center.model.dto.request;

import bg.tu_varna.sit.ticket_center.model.enums.EventType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EventForm {

    @NotBlank(message = "Въведете заглавие")
    @Size(max = 150, message = "Най-много 150 знака")
    private String title;

    @Size(max = 2000, message = "Най-много 2000 знака")
    private String description;

    @NotNull(message = "Изберете вид")
    private EventType type;

    @NotBlank(message = "Въведете град")
    @Size(max = 80, message = "Най-много 80 знака")
    private String city;

    @NotBlank(message = "Въведете място на провеждане")
    @Size(max = 150, message = "Най-много 150 знака")
    private String venue;

    @Size(max = 200, message = "Най-много 200 знака")
    private String address;

    @NotNull(message = "Въведете дата и час")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private LocalDateTime startsAt;

    @NotNull(message = "Въведете ограничение")
    @Min(value = 1, message = "Поне 1 билет на човек")
    @Max(value = 100, message = "Най-много 100 билета на човек")
    private Integer maxTicketsPerPerson;

    @Valid
    @NotEmpty(message = "Добавете поне един вид места")
    @Size(max = 10, message = "Най-много 10 вида места")
    @Builder.Default
    private List<SeatCategoryForm> categories = new ArrayList<>();

    @NotEmpty(message = "Изберете поне един разпространител")
    @Builder.Default
    private Set<Long> distributorIds = new LinkedHashSet<>();

    /** Версията, която потребителят е редактирал; празна при ново събитие. */
    private Long version;
}
