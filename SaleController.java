package bg.tu_varna.sit.ticket_center.controller.web;

import bg.tu_varna.sit.ticket_center.component.AppUserPrincipal;
import bg.tu_varna.sit.ticket_center.exception.BusinessRuleException;
import bg.tu_varna.sit.ticket_center.model.dto.request.SaleForm;
import bg.tu_varna.sit.ticket_center.model.dto.response.SaleResponse;
import bg.tu_varna.sit.ticket_center.service.EventService;
import bg.tu_varna.sit.ticket_center.service.SaleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequiredArgsConstructor
public class SaleController {

    private final SaleService saleService;
    private final EventService eventService;

    @GetMapping("/events/{eventId}/sell")
    public String form(@PathVariable Long eventId, @AuthenticationPrincipal AppUserPrincipal actor, Model model,
                       RedirectAttributes redirect) {
        if (!eventService.get(eventId, actor).canBeSoldBy(actor.getId())) {
            Flash.error(redirect, "Билети се продават след приета заявка и докато събитието е в продажба.");
            return "redirect:/events/" + eventId;
        }
        model.addAttribute("form", new SaleForm());
        return showForm(eventId, actor, model);
    }

    @PostMapping("/events/{eventId}/sell")
    public String sell(@PathVariable Long eventId, @Valid @ModelAttribute("form") SaleForm form, BindingResult errors,
                       @AuthenticationPrincipal AppUserPrincipal actor, Model model, RedirectAttributes redirect) {
        if (!errors.hasErrors()) {
            try {
                SaleResponse sale = saleService.sell(eventId, form, actor);
                Flash.success(redirect, "Продажбата е записана.");
                return "redirect:/sales/" + sale.id();
            } catch (BusinessRuleException e) {
                errors.reject("business", e.getMessage());
            }
        }
        return showForm(eventId, actor, model);
    }

    @GetMapping("/sales")
    public String list(@RequestParam(required = false) Long eventId, @RequestParam(defaultValue = "0") int page,
                       @AuthenticationPrincipal AppUserPrincipal actor, Model model) {
        model.addAttribute("sales", saleService.search(eventId, page, actor));
        model.addAttribute("eventId", eventId);
        if (eventId != null) {
            model.addAttribute("event", eventService.get(eventId, actor));
        }
        return "sales/list";
    }

    @GetMapping("/sales/{id}")
    public String details(@PathVariable Long id, @AuthenticationPrincipal AppUserPrincipal actor, Model model) {
        model.addAttribute("sale", saleService.get(id, actor));
        return "sales/details";
    }

    private String showForm(Long eventId, AppUserPrincipal actor, Model model) {
        model.addAttribute("event", eventService.get(eventId, actor));
        model.addAttribute("seatMap", saleService.getSeatMap(eventId, actor));
        return "sales/form";
    }
}
