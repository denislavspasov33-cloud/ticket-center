package bg.tu_varna.sit.ticket_center.controller.web;

import bg.tu_varna.sit.ticket_center.ai.EventForecast;
import bg.tu_varna.sit.ticket_center.ai.SalesForecastService;
import bg.tu_varna.sit.ticket_center.component.AppUserPrincipal;
import bg.tu_varna.sit.ticket_center.exception.BusinessRuleException;
import bg.tu_varna.sit.ticket_center.model.dto.request.EventFilter;
import bg.tu_varna.sit.ticket_center.model.dto.request.EventForm;
import bg.tu_varna.sit.ticket_center.model.dto.request.RatingForm;
import bg.tu_varna.sit.ticket_center.model.dto.request.SeatCategoryForm;
import bg.tu_varna.sit.ticket_center.model.dto.response.EventDistributorResponse;
import bg.tu_varna.sit.ticket_center.model.dto.response.EventResponse;
import bg.tu_varna.sit.ticket_center.model.enums.RequestStatus;
import bg.tu_varna.sit.ticket_center.service.EventService;
import bg.tu_varna.sit.ticket_center.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/events")
@RequiredArgsConstructor
public class EventController {

    private final EventService eventService;
    private final UserService userService;
    private final SalesForecastService forecastService;

    @GetMapping
    public String list(EventFilter filter, @RequestParam(defaultValue = "0") int page,
                       @AuthenticationPrincipal AppUserPrincipal actor, Model model) {
        model.addAttribute("filter", filter);
        model.addAttribute("events", eventService.search(filter, page, actor));
        // Филтърът се пази при преминаване към друга страница.
        model.addAttribute("listUrl", UriComponentsBuilder.fromPath("/events")
                .queryParamIfPresent("text", Optional.ofNullable(filter.text()))
                .queryParamIfPresent("type", Optional.ofNullable(filter.type()))
                .queryParamIfPresent("status", Optional.ofNullable(filter.status()))
                .encode().toUriString());
        return "events/list";
    }

    @GetMapping("/{id}")
    public String details(@PathVariable Long id, @AuthenticationPrincipal AppUserPrincipal actor, Model model) {
        EventResponse event = eventService.get(id, actor);
        EventForecast forecast = actor.isDistributor() ? null : forecastService.forecast(id, actor).orElse(null);
        model.addAttribute("event", event);
        model.addAttribute("owner", actor.isOrganizer());
        model.addAttribute("canSell", event.canBeSoldBy(actor.getId()));
        model.addAttribute("forecast", forecast);
        return "events/details";
    }

    @GetMapping("/new")
    public String newEvent(Model model) {
        EventForm form = new EventForm();
        form.setMaxTicketsPerPerson(4);
        form.getCategories().add(SeatCategoryForm.builder().name("Партер").seated(true).build());
        model.addAttribute("form", form);
        return showForm(model);
    }

    @PostMapping("/new")
    public String create(@Valid @ModelAttribute("form") EventForm form, BindingResult errors, Model model,
                         @AuthenticationPrincipal AppUserPrincipal actor, RedirectAttributes redirect) {
        if (!errors.hasErrors()) {
            try {
                EventResponse event = eventService.create(form, actor);
                Flash.success(redirect, "Събитието е създадено, заявките към разпространителите са изпратени.");
                return "redirect:/events/" + event.id();
            } catch (BusinessRuleException e) {
                errors.reject("business", e.getMessage());
            }
        }
        return showForm(model);
    }

    @GetMapping("/{id}/edit")
    public String edit(@PathVariable Long id, @AuthenticationPrincipal AppUserPrincipal actor, Model model) {
        EventResponse event = eventService.get(id, actor);
        if (!event.onSale()) {
            throw new BusinessRuleException("Събитието е приключило или отменено и не може да се променя.");
        }
        model.addAttribute("form", toForm(event));
        model.addAttribute("eventId", id);
        return showForm(model);
    }

    @PostMapping("/{id}/edit")
    public String update(@PathVariable Long id, @Valid @ModelAttribute("form") EventForm form, BindingResult errors,
                         Model model, @AuthenticationPrincipal AppUserPrincipal actor, RedirectAttributes redirect) {
        if (!errors.hasErrors()) {
            try {
                eventService.update(id, form, actor);
                Flash.success(redirect, "Промените са запазени.");
                return "redirect:/events/" + id;
            } catch (BusinessRuleException e) {
                errors.reject("business", e.getMessage());
            }
        }
        model.addAttribute("eventId", id);
        return showForm(model);
    }

    @PostMapping("/{id}/cancel")
    public String cancel(@PathVariable Long id, @AuthenticationPrincipal AppUserPrincipal actor,
                         RedirectAttributes redirect) {
        Flash.run(redirect, "Събитието е отменено. Разпространителите са известени.",
                () -> eventService.cancel(id, actor));
        return "redirect:/events/" + id;
    }

    @PostMapping("/{id}/distributors/{distributorId}/rating")
    public String rate(@PathVariable Long id, @PathVariable Long distributorId, @Valid RatingForm form,
                       BindingResult errors, @AuthenticationPrincipal AppUserPrincipal actor,
                       RedirectAttributes redirect) {
        if (errors.hasErrors()) {
            Flash.error(redirect, errors.getAllErrors().getFirst().getDefaultMessage());
        } else {
            Flash.run(redirect, "Оценката е записана.",
                    () -> eventService.rateDistributor(id, distributorId, form, actor));
        }
        return "redirect:/events/" + id;
    }

    private String showForm(Model model) {
        model.addAttribute("distributors", userService.findActiveDistributors());
        return "events/form";
    }

    private EventForm toForm(EventResponse event) {
        List<SeatCategoryForm> categories = new ArrayList<>(event.categories().stream()
                .map(c -> new SeatCategoryForm(c.id(), c.name(), c.price(), c.seated(), c.rowCount(), c.seatsPerRow(),
                        c.capacity()))
                .toList());
        return EventForm.builder()
                .title(event.title()).description(event.description()).type(event.type()).city(event.city())
                .venue(event.venue()).address(event.address()).startsAt(event.startsAt())
                .maxTicketsPerPerson(event.maxTicketsPerPerson()).version(event.version()).categories(categories)
                .distributorIds(event.distributors().stream()
                        .filter(d -> d.status() == RequestStatus.PENDING || d.status() == RequestStatus.ACCEPTED)
                        .map(EventDistributorResponse::distributorId).collect(Collectors.toSet()))
                .build();
    }
}
