package bg.tu_varna.sit.ticket_center.controller.api;

import bg.tu_varna.sit.ticket_center.component.AppUserPrincipal;
import bg.tu_varna.sit.ticket_center.model.dto.request.ReportFilter;
import bg.tu_varna.sit.ticket_center.model.dto.response.DistributorReport;
import bg.tu_varna.sit.ticket_center.model.dto.response.EventReport;
import bg.tu_varna.sit.ticket_center.service.ReportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Справки", description = "За произволен период; всеки вижда само своите данни")
@RestController
@RequestMapping("/api/reports")
@RequiredArgsConstructor
public class ReportApiController {

    private final ReportService reportService;

    @Operation(summary = "Събитията в периода: дата, статус, място, продажби")
    @GetMapping("/events")
    public EventReport events(@ParameterObject ReportFilter filter, @AuthenticationPrincipal AppUserPrincipal actor) {
        return reportService.events(filter, actor);
    }

    @Operation(summary = "Продадените билети по разпространител и вид събитие")
    @GetMapping("/distributors")
    public DistributorReport distributors(@ParameterObject ReportFilter filter,
                                          @AuthenticationPrincipal AppUserPrincipal actor) {
        return reportService.distributors(filter, actor);
    }
}
