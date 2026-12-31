package bg.tu_varna.sit.ticket_center.controller.web;

import bg.tu_varna.sit.ticket_center.component.AppUserPrincipal;
import bg.tu_varna.sit.ticket_center.model.dto.request.EventFilter;
import bg.tu_varna.sit.ticket_center.model.dto.request.ReportFilter;
import bg.tu_varna.sit.ticket_center.model.dto.response.DistributorReport;
import bg.tu_varna.sit.ticket_center.model.enums.EventStatus;
import bg.tu_varna.sit.ticket_center.model.enums.RequestStatus;
import bg.tu_varna.sit.ticket_center.service.DistributionRequestService;
import bg.tu_varna.sit.ticket_center.service.EventService;
import bg.tu_varna.sit.ticket_center.service.NotificationService;
import bg.tu_varna.sit.ticket_center.service.ReportService;
import bg.tu_varna.sit.ticket_center.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.math.BigDecimal;

@Controller
@RequiredArgsConstructor
public class HomeController {

    private static final int SHOWN_EVENTS = 8;
    private static final int SHOWN_NOTIFICATIONS = 5;

    private final EventService eventService;
    private final DistributionRequestService requestService;
    private final ReportService reportService;
    private final NotificationService notificationService;
    private final UserService userService;

    @GetMapping("/login")
    public String login(@AuthenticationPrincipal AppUserPrincipal actor) {
        return actor == null ? "login" : "redirect:/";
    }

    @GetMapping("/")
    public String home(@AuthenticationPrincipal AppUserPrincipal actor, Model model) {
        var active = eventService.search(new EventFilter(null, null, EventStatus.ACTIVE), 0, actor);
        model.addAttribute("events", active.items().stream().limit(SHOWN_EVENTS).toList());
        model.addAttribute("activeCount", active.totalItems());

        // Без дати справката обхваща последните 30 дни.
        var lastMonth = reportService.distributors(new ReportFilter(null, null, null, null, null), actor).sections();
        model.addAttribute("monthTickets", lastMonth.stream().mapToLong(DistributorReport.Section::tickets).sum());
        model.addAttribute("monthRevenue", lastMonth.stream().map(DistributorReport.Section::revenue)
                .reduce(BigDecimal.ZERO, BigDecimal::add));

        model.addAttribute("notifications", notificationService.findMine(actor, 0).items().stream()
                .limit(SHOWN_NOTIFICATIONS).toList());
        if (actor.isDistributor()) {
            model.addAttribute("pending", requestService.findMine(actor).stream()
                    .filter(r -> r.status() == RequestStatus.PENDING && r.eventStatus() == EventStatus.ACTIVE).toList());
            model.addAttribute("rating", userService.getDistributor(actor.getId()).rating());
        }
        if (actor.isAdmin()) {
            model.addAttribute("organizerCount", userService.findOrganizers().size());
            model.addAttribute("distributorCount", userService.findDistributors().size());
        }
        return "home";
    }
}
