package bg.tu_varna.sit.ticket_center.controller.web;

import bg.tu_varna.sit.ticket_center.component.AppUserPrincipal;
import bg.tu_varna.sit.ticket_center.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;

    @GetMapping
    public String list(@RequestParam(defaultValue = "0") int page, @AuthenticationPrincipal AppUserPrincipal actor,
                       Model model) {
        model.addAttribute("notifications", notificationService.findMine(actor, page));
        return "notifications";
    }

    /** Отбелязва известието като прочетено и отваря събитието, за което се отнася. */
    @PostMapping("/{id}/open")
    public String open(@PathVariable Long id, @AuthenticationPrincipal AppUserPrincipal actor) {
        Long eventId = notificationService.markRead(id, actor);
        return eventId == null ? "redirect:/notifications" : "redirect:/events/" + eventId;
    }

    @PostMapping("/read-all")
    public String readAll(@AuthenticationPrincipal AppUserPrincipal actor) {
        notificationService.markAllRead(actor);
        return "redirect:/notifications";
    }
}
