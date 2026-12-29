package bg.tu_varna.sit.ticket_center.model.dto.request;

import jakarta.validation.constraints.*;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/** Профилни данни на организатор или разпространител. */
@Data
@NoArgsConstructor
public class ProfileForm {

    @NotBlank(message = "Въведете име и фамилия")
    @Size(max = 120, message = "Най-много 120 знака")
    private String fullName;

    @NotBlank(message = "Въведете имейл")
    @Email(message = "Невалиден имейл")
    @Size(max = 120, message = "Най-много 120 знака")
    private String email;

    @Pattern(regexp = "^$|^\\+?[0-9 ]{6,20}$", message = "Невалиден телефон")
    private String phone;

    @NotBlank(message = "Въведете фирма или име на дейността")
    @Size(max = 150, message = "Най-много 150 знака")
    private String companyName;

    @Pattern(regexp = "^$|^[0-9]{9}([0-9]{4})?$", message = "ЕИК е 9 или 13 цифри")
    private String eik;

    @NotBlank(message = "Въведете град")
    @Size(max = 80, message = "Най-много 80 знака")
    private String city;

    @Size(max = 1000, message = "Най-много 1000 знака")
    private String description;

    @NotNull(message = "Въведете хонорар")
    @DecimalMin(value = "0", message = "Хонорарът е между 0 и 100 %")
    @DecimalMax(value = "100", message = "Хонорарът е между 0 и 100 %")
    @Digits(integer = 3, fraction = 2, message = "До два знака след запетаята")
    private BigDecimal honorariumPercent;
}
