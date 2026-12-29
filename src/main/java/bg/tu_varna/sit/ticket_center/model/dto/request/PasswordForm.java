package bg.tu_varna.sit.ticket_center.model.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.ToString;

@Data
@ToString(exclude = {"currentPassword", "newPassword"})
public class PasswordForm {

    @NotBlank(message = "Въведете текущата парола")
    private String currentPassword;

    @NotBlank(message = "Въведете нова парола")
    @Size(min = 8, max = 72, message = "Паролата е между 8 и 72 знака")
    private String newPassword;
}
