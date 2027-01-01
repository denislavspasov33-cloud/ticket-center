package bg.tu_varna.sit.ticket_center.controller.api;

import bg.tu_varna.sit.ticket_center.model.dto.request.CreateClientForm;
import bg.tu_varna.sit.ticket_center.model.dto.request.ProfileForm;
import bg.tu_varna.sit.ticket_center.model.dto.response.ClientResponse;
import bg.tu_varna.sit.ticket_center.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Потребители", description = "Само за администратор")
@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserApiController {

    private final UserService userService;

    @Operation(summary = "Създава организатор или разпространител")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ClientResponse create(@Valid @RequestBody CreateClientForm form) {
        return userService.createClient(form);
    }

    @Operation(summary = "Организаторите")
    @GetMapping("/organizers")
    public List<ClientResponse> organizers() {
        return userService.findOrganizers();
    }

    @Operation(summary = "Разпространителите с техния рейтинг")
    @GetMapping("/distributors")
    public List<ClientResponse> distributors() {
        return userService.findDistributors();
    }

    @Operation(summary = "Променя профилните данни")
    @PutMapping("/{id}")
    public ClientResponse update(@PathVariable Long id, @Valid @RequestBody ProfileForm form) {
        return userService.updateClient(id, form);
    }

    @Operation(summary = "Активира или деактивира профил")
    @PutMapping("/{id}/enabled")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void setEnabled(@PathVariable Long id, @RequestParam boolean value) {
        userService.setEnabled(id, value);
    }
}
