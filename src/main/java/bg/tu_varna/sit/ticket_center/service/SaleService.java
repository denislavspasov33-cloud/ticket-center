package bg.tu_varna.sit.ticket_center.service;

import bg.tu_varna.sit.ticket_center.component.AppUserPrincipal;
import bg.tu_varna.sit.ticket_center.model.dto.request.SaleForm;
import bg.tu_varna.sit.ticket_center.model.dto.response.PageResponse;
import bg.tu_varna.sit.ticket_center.model.dto.response.SaleResponse;
import bg.tu_varna.sit.ticket_center.model.dto.response.SaleSummaryResponse;
import bg.tu_varna.sit.ticket_center.model.dto.response.SeatMapResponse;

public interface SaleService {

    SeatMapResponse getSeatMap(Long eventId, AppUserPrincipal actor);

    SaleResponse sell(Long eventId, SaleForm form, AppUserPrincipal actor);

    SaleResponse get(Long id, AppUserPrincipal actor);

    /** Продажбите, които потребителят може да вижда; eventId е по избор. */
    PageResponse<SaleSummaryResponse> search(Long eventId, int page, AppUserPrincipal actor);
}
