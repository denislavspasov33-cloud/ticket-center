package bg.tu_varna.sit.ticket_center.model.dto.request;

import bg.tu_varna.sit.ticket_center.model.enums.Role;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;

@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true, exclude = "password")
public class CreateClientForm extends ProfileForm {

    @NotNull(message = "Изберете роля")
    private Role role;

    @NotNull(message = "Въведете потребителско име")
    @Pattern(regexp = "[a-zA-Z0-9._-]{3,50}", message = "3-50 знака: латински букви, цифри, точка, тире")
    private String username;

    @NotNull(message = "Въведете парола")
    @Size(min = 8, max = 72, message = "Паролата е между 8 и 72 знака")
    private String password;
}
