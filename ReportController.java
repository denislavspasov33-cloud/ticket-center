package bg.tu_varna.sit.ticket_center.controller.web;

import bg.tu_varna.sit.ticket_center.component.AppUserPrincipal;
import bg.tu_varna.sit.ticket_center.exception.BusinessRuleException;
import bg.tu_varna.sit.ticket_center.model.dto.request.ReportFilter;
import bg.tu_varna.sit.ticket_center.service.ReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/reports")
@RequiredArgsConstructor
public class ReportController {

    private final ReportService reportService;

    @GetMapping("/events")
    public String events(ReportFilter filter, @AuthenticationPrincipal AppUserPrincipal actor, Model model) {
        model.addAttribute("filter", filter);
        try {
            model.addAttribute("report", reportService.events(filter, actor));
        } catch (BusinessRuleException e) {
            model.addAttribute("error", e.getMessage());
        }
        return "reports/events";
    }

    @GetMapping("/distributors")
    public String distributors(ReportFilter filter, @AuthenticationPrincipal AppUserPrincipal actor, Model model) {
        model.addAttribute("filter", filter);
        model.addAttribute("choices", reportService.selectableDistributors(actor));
        try {
            model.addAttribute("report", reportService.distributors(filter, actor));
        } catch (BusinessRuleException e) {
            model.addAttribute("error", e.getMessage());
        }
        return "reports/distributors";
    }
}
