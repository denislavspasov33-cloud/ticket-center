package bg.tu_varna.sit.ticket_center.controller.web;

import bg.tu_varna.sit.ticket_center.component.AppUserPrincipal;
import bg.tu_varna.sit.ticket_center.model.enums.EventStatus;
import bg.tu_varna.sit.ticket_center.model.enums.EventType;
import bg.tu_varna.sit.ticket_center.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/** Данни, нужни на всички страници: влезлият потребител, непрочетените известия, списъците за избор. */
@ControllerAdvice(basePackageClasses = CommonModel.class)
@RequiredArgsConstructor
public class CommonModel {

    private final NotificationService notificationService;

    @ModelAttribute("me")
    public AppUserPrincipal me(@AuthenticationPrincipal AppUserPrincipal actor) {
        return actor;
    }

    @ModelAttribute("unread")
    public long unread(@AuthenticationPrincipal AppUserPrincipal actor) {
        return actor == null ? 0 : notificationService.countUnread(actor);
    }

    @ModelAttribute("eventTypes")
    public EventType[] eventTypes() {
        return EventType.values();
    }

    @ModelAttribute("eventStatuses")
    public EventStatus[] eventStatuses() {
        return EventStatus.values();
    }
}
