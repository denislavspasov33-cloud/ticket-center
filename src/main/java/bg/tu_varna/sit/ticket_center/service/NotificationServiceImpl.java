package bg.tu_varna.sit.ticket_center.service;

import bg.tu_varna.sit.ticket_center.component.AppUserPrincipal;
import bg.tu_varna.sit.ticket_center.exception.ResourceNotFoundException;
import bg.tu_varna.sit.ticket_center.model.dto.response.NotificationResponse;
import bg.tu_varna.sit.ticket_center.model.dto.response.PageResponse;
import bg.tu_varna.sit.ticket_center.model.entity.Event;
import bg.tu_varna.sit.ticket_center.model.entity.Notification;
import bg.tu_varna.sit.ticket_center.model.entity.User;
import bg.tu_varna.sit.ticket_center.model.enums.NotificationType;
import bg.tu_varna.sit.ticket_center.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class NotificationServiceImpl implements NotificationService {

    private static final int PAGE_SIZE = 20;
    private static final int MAX_MESSAGE = 500;

    private final NotificationRepository notificationRepository;
    private final Clock clock;

    @Override
    @Transactional
    public void send(User recipient, NotificationType type, Event event, String message) {
        Notification notification = new Notification();
        notification.setRecipient(recipient);
        notification.setType(type);
        notification.setEvent(event);
        notification.setMessage(message.length() > MAX_MESSAGE ? message.substring(0, MAX_MESSAGE) : message);
        notification.setCreatedAt(LocalDateTime.now(clock));
        notificationRepository.save(notification);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<NotificationResponse> findMine(AppUserPrincipal actor, int page) {
        return PageResponse.of(notificationRepository
                .findAllByRecipientIdOrderByCreatedAtDescIdDesc(actor.getId(),
                        PageRequest.of(Math.max(page, 0), PAGE_SIZE))
                .map(n -> new NotificationResponse(n.getId(), n.getType(), n.getMessage(),
                        n.getEvent() == null ? null : n.getEvent().getId(), n.getCreatedAt(),
                        n.getReadAt() != null)));
    }

    @Override
    @Transactional(readOnly = true)
    public long countUnread(AppUserPrincipal actor) {
        return notificationRepository.countByRecipientIdAndReadAtIsNull(actor.getId());
    }

    @Override
    @Transactional
    public Long markRead(Long id, AppUserPrincipal actor) {
        Notification notification = notificationRepository.findByIdAndRecipientId(id, actor.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Няма такова известие"));
        if (notification.getReadAt() == null) {
            notification.setReadAt(LocalDateTime.now(clock));
        }
        return notification.getEvent() == null ? null : notification.getEvent().getId();
    }

    @Override
    @Transactional
    public void markAllRead(AppUserPrincipal actor) {
        notificationRepository.markAllRead(actor.getId(), LocalDateTime.now(clock));
    }
}
