package bg.tu_varna.sit.ticket_center.controller.api;

import bg.tu_varna.sit.ticket_center.component.AppUserPrincipal;
import bg.tu_varna.sit.ticket_center.model.dto.response.DistributionRequestResponse;
import bg.tu_varna.sit.ticket_center.service.DistributionRequestService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Заявки към разпространител")
@RestController
@RequestMapping("/api/requests")
@RequiredArgsConstructor
public class RequestApiController {

    private final DistributionRequestService requestService;

    @Operation(summary = "Получените заявки")
    @GetMapping
    public List<DistributionRequestResponse> mine(@AuthenticationPrincipal AppUserPrincipal actor) {
        return requestService.findMine(actor);
    }

    @Operation(summary = "Приема заявка")
    @PostMapping("/{id}/accept")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void accept(@PathVariable Long id, @AuthenticationPrincipal AppUserPrincipal actor) {
        requestService.answer(id, true, actor);
    }

    @Operation(summary = "Отказва заявка")
    @PostMapping("/{id}/decline")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void decline(@PathVariable Long id, @AuthenticationPrincipal AppUserPrincipal actor) {
        requestService.answer(id, false, actor);
    }
}
