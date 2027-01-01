package bg.tu_varna.sit.ticket_center.controller.api;

import bg.tu_varna.sit.ticket_center.ai.EventForecast;
import bg.tu_varna.sit.ticket_center.ai.SalesForecastService;
import bg.tu_varna.sit.ticket_center.component.AppUserPrincipal;
import bg.tu_varna.sit.ticket_center.exception.ResourceNotFoundException;
import bg.tu_varna.sit.ticket_center.model.dto.request.EventFilter;
import bg.tu_varna.sit.ticket_center.model.dto.request.EventForm;
import bg.tu_varna.sit.ticket_center.model.dto.request.RatingForm;
import bg.tu_varna.sit.ticket_center.model.dto.response.EventResponse;
import bg.tu_varna.sit.ticket_center.model.dto.response.EventSummaryResponse;
import bg.tu_varna.sit.ticket_center.model.dto.response.PageResponse;
import bg.tu_varna.sit.ticket_center.service.EventService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Събития")
@RestController
@RequestMapping("/api/events")
@RequiredArgsConstructor
public class EventApiController {

    private final EventService eventService;
    private final SalesForecastService forecastService;

    @Operation(summary = "Събитията, до които потребителят има достъп")
    @GetMapping
    public PageResponse<EventSummaryResponse> search(@ParameterObject EventFilter filter,
                                                     @RequestParam(defaultValue = "0") int page,
                                                     @AuthenticationPrincipal AppUserPrincipal actor) {
        return eventService.search(filter, page, actor);
    }

    @Operation(summary = "Едно събитие с видовете места и разпространителите")
    @GetMapping("/{id}")
    public EventResponse get(@PathVariable Long id, @AuthenticationPrincipal AppUserPrincipal actor) {
        return eventService.get(id, actor);
    }

    @Operation(summary = "Създава събитие и изпраща заявки до избраните разпространители (организатор)")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EventResponse create(@Valid @RequestBody EventForm form, @AuthenticationPrincipal AppUserPrincipal actor) {
        return eventService.create(form, actor);
    }

    @Operation(summary = "Редактира събитие (неговият организатор)")
    @PutMapping("/{id}")
    public EventResponse update(@PathVariable Long id, @Valid @RequestBody EventForm form,
                                @AuthenticationPrincipal AppUserPrincipal actor) {
        return eventService.update(id, form, actor);
    }

    @Operation(summary = "Отменя събитие (неговият организатор)")
    @PostMapping("/{id}/cancel")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancel(@PathVariable Long id, @AuthenticationPrincipal AppUserPrincipal actor) {
        eventService.cancel(id, actor);
    }

    @Operation(summary = "Оценява разпространител по приключило събитие")
    @PutMapping("/{id}/distributors/{distributorId}/rating")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void rate(@PathVariable Long id, @PathVariable Long distributorId, @Valid @RequestBody RatingForm form,
                     @AuthenticationPrincipal AppUserPrincipal actor) {
        eventService.rateDistributor(id, distributorId, form, actor);
    }

    @Operation(summary = "AI прогноза за продажбите")
    @GetMapping("/{id}/forecast")
    public EventForecast forecast(@PathVariable Long id, @AuthenticationPrincipal AppUserPrincipal actor) {
        return forecastService.forecast(id, actor)
                .orElseThrow(() -> new ResourceNotFoundException("За това събитие няма прогноза"));
    }
}
