package bg.tu_varna.sit.ticket_center.service;

import bg.tu_varna.sit.ticket_center.component.AppUserPrincipal;
import bg.tu_varna.sit.ticket_center.model.dto.response.DistributionRequestResponse;

import java.util.List;

public interface DistributionRequestService {

    /** Заявките, получени от разпространителя. */
    List<DistributionRequestResponse> findMine(AppUserPrincipal actor);

    void answer(Long requestId, boolean accept, AppUserPrincipal actor);
}
