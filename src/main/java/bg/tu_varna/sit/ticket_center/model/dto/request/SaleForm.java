package bg.tu_varna.sit.ticket_center.model.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Формуляр за закупуване: данни за купувача и избрани места. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SaleForm {

    @NotBlank(message = "Въведете име на купувача")
    @Size(max = 120, message = "Най-много 120 знака")
    private String buyerName;

    @NotBlank(message = "Въведете имейл на купувача")
    @Email(message = "Невалиден имейл")
    @Size(max = 120, message = "Най-много 120 знака")
    private String buyerEmail;

    @Pattern(regexp = "^$|^\\+?[0-9 ]{6,20}$", message = "Невалиден телефон")
    private String buyerPhone;

    /** Избраните номерирани места. */
    @Valid
    @Builder.Default
    private List<SeatSelection> seats = new ArrayList<>();

    /** Брой билети за видовете места без номера: id на вида -> брой. */
    @Builder.Default
    private Map<Long, @Min(value = 0, message = "Невалиден брой") Integer> quantities = new LinkedHashMap<>();

    /** Избрано ли е мястото - за да се запази изборът при грешка във формата. */
    public boolean hasSeat(Long categoryId, int row, int seat) {
        return seats != null && seats.contains(new SeatSelection(categoryId, row, seat));
    }
}
