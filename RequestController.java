package bg.tu_varna.sit.ticket_center.controller.web;

import bg.tu_varna.sit.ticket_center.component.AppUserPrincipal;
import bg.tu_varna.sit.ticket_center.service.DistributionRequestService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/requests")
@RequiredArgsConstructor
public class RequestController {

    private final DistributionRequestService requestService;

    @GetMapping
    public String list(@AuthenticationPrincipal AppUserPrincipal actor, Model model) {
        model.addAttribute("requests", requestService.findMine(actor));
        return "requests";
    }

    @PostMapping("/{id}")
    public String answer(@PathVariable Long id, @RequestParam boolean accept,
                         @AuthenticationPrincipal AppUserPrincipal actor, RedirectAttributes redirect) {
        Flash.run(redirect, accept ? "Заявката е приета. Вече можете да продавате билети." : "Заявката е отказана.",
                () -> requestService.answer(id, accept, actor));
        return "redirect:/requests";
    }
}
