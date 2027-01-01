package bg.tu_varna.sit.ticket_center.controller.api;

import bg.tu_varna.sit.ticket_center.component.AppUserPrincipal;
import bg.tu_varna.sit.ticket_center.model.dto.request.SaleForm;
import bg.tu_varna.sit.ticket_center.model.dto.response.PageResponse;
import bg.tu_varna.sit.ticket_center.model.dto.response.SaleResponse;
import bg.tu_varna.sit.ticket_center.model.dto.response.SaleSummaryResponse;
import bg.tu_varna.sit.ticket_center.model.dto.response.SeatMapResponse;
import bg.tu_varna.sit.ticket_center.service.SaleService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Продажби")
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class SaleApiController {

    private final SaleService saleService;

    @Operation(summary = "Свободните и заетите места")
    @GetMapping("/events/{eventId}/seats")
    public SeatMapResponse seats(@PathVariable Long eventId, @AuthenticationPrincipal AppUserPrincipal actor) {
        return saleService.getSeatMap(eventId, actor);
    }

    @Operation(summary = "Продава билети (разпространител с приета заявка)")
    @PostMapping("/events/{eventId}/sales")
    @ResponseStatus(HttpStatus.CREATED)
    public SaleResponse sell(@PathVariable Long eventId, @Valid @RequestBody SaleForm form,
                             @AuthenticationPrincipal AppUserPrincipal actor) {
        return saleService.sell(eventId, form, actor);
    }

    @Operation(summary = "Продажбите, които потребителят може да вижда")
    @GetMapping("/sales")
    public PageResponse<SaleSummaryResponse> search(@RequestParam(required = false) Long eventId,
                                                    @RequestParam(defaultValue = "0") int page,
                                                    @AuthenticationPrincipal AppUserPrincipal actor) {
        return saleService.search(eventId, page, actor);
    }

    @Operation(summary = "Една продажба с билетите")
    @GetMapping("/sales/{id}")
    public SaleResponse get(@PathVariable Long id, @AuthenticationPrincipal AppUserPrincipal actor) {
        return saleService.get(id, actor);
    }
}
