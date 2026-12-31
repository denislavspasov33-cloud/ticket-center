package bg.tu_varna.sit.ticket_center.service;

import bg.tu_varna.sit.ticket_center.component.AppUserPrincipal;
import bg.tu_varna.sit.ticket_center.model.dto.request.ReportFilter;
import bg.tu_varna.sit.ticket_center.model.dto.response.ClientResponse;
import bg.tu_varna.sit.ticket_center.model.dto.response.DistributorReport;
import bg.tu_varna.sit.ticket_center.model.dto.response.EventReport;

import java.util.List;

public interface ReportService {

    EventReport events(ReportFilter filter, AppUserPrincipal actor);

    DistributorReport distributors(ReportFilter filter, AppUserPrincipal actor);

    /** Разпространителите, за които потребителят може да поиска справка. */
    List<ClientResponse> selectableDistributors(AppUserPrincipal actor);
}
