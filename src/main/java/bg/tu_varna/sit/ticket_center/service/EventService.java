package bg.tu_varna.sit.ticket_center.service;

import bg.tu_varna.sit.ticket_center.component.AppUserPrincipal;
import bg.tu_varna.sit.ticket_center.model.dto.request.EventFilter;
import bg.tu_varna.sit.ticket_center.model.dto.request.EventForm;
import bg.tu_varna.sit.ticket_center.model.dto.request.RatingForm;
import bg.tu_varna.sit.ticket_center.model.dto.response.EventResponse;
import bg.tu_varna.sit.ticket_center.model.dto.response.EventSummaryResponse;
import bg.tu_varna.sit.ticket_center.model.dto.response.PageResponse;

public interface EventService {

    /** Събитията, до които потребителят има достъп. */
    PageResponse<EventSummaryResponse> search(EventFilter filter, int page, AppUserPrincipal actor);

    EventResponse get(Long id, AppUserPrincipal actor);

    /** Създава събитие и изпраща заявки до избраните разпространители. */
    EventResponse create(EventForm form, AppUserPrincipal actor);

    EventResponse update(Long id, EventForm form, AppUserPrincipal actor);

    void cancel(Long id, AppUserPrincipal actor);

    /** Оценява разпространител по приключило събитие; повторната оценка заменя предишната. */
    void rateDistributor(Long eventId, Long distributorId, RatingForm form, AppUserPrincipal actor);

    /** Приключва събитията, чийто начален час е минал. Връща броя им. */
    int completePastEvents();
}
