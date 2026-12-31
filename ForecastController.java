package bg.tu_varna.sit.ticket_center.controller.web;

import bg.tu_varna.sit.ticket_center.ai.EventForecast;
import bg.tu_varna.sit.ticket_center.ai.SalesForecastService;
import bg.tu_varna.sit.ticket_center.component.AppUserPrincipal;
import bg.tu_varna.sit.ticket_center.model.dto.request.EventFilter;
import bg.tu_varna.sit.ticket_center.model.dto.response.EventSummaryResponse;
import bg.tu_varna.sit.ticket_center.model.enums.EventStatus;
import bg.tu_varna.sit.ticket_center.service.EventService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/** Обзор на AI прогнозите за всички събития в продажба и качеството на модела. */
@Controller
@RequiredArgsConstructor
public class ForecastController {

    private final EventService eventService;
    private final SalesForecastService forecastService;

    public record Row(EventSummaryResponse event, EventForecast forecast) {
    }

    @GetMapping("/forecast")
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public String overview(@RequestParam(defaultValue = "0") int page,
                           @AuthenticationPrincipal AppUserPrincipal actor, Model model) {
        var events = eventService.search(new EventFilter(null, null, EventStatus.ACTIVE), page, actor);
        model.addAttribute("events", events);
        model.addAttribute("rows", events.items().stream()
                .map(e -> new Row(e, forecastService.forecast(e.id(), actor).orElse(null)))
                .filter(r -> r.forecast() != null)
                .toList());
        model.addAttribute("quality", forecastService.quality().orElse(null));
        model.addAttribute("training", forecastService.isTraining());
        return "forecast";
    }
}
