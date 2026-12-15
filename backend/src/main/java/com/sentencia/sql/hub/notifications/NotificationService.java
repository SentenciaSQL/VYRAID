package com.sentencia.sql.hub.notifications;

import com.sentencia.sql.hub.infrastructure.error.ApiException;
import com.sentencia.sql.hub.infrastructure.http.PageResponse;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.UUID;

@Service
public class NotificationService {

    private final NotificationRepository notifications;

    public NotificationService(NotificationRepository notifications) {
        this.notifications = notifications;
    }

    public PageResponse<Notification> list(UUID userId, Pageable pageable) {
        return PageResponse.from(notifications.findByUserIdOrderByCreatedAtDesc(userId, pageable));
    }

    @Transactional
    public Notification markRead(UUID userId, UUID id) {
        Notification notification = notifications.findByIdAndUserId(id, userId)
                .orElseThrow(() -> ApiException.notFound("Notificación no encontrada."));
        notification.setRead(true);
        return notifications.save(notification);
    }

    @Transactional
    public void push(UUID userId, String type, String title, String body, Map<String, Object> payload) {
        Notification notification = new Notification();
        notification.setUserId(userId);
        notification.setType(type);
        notification.setTitle(title);
        notification.setBody(body);
        notification.setPayload(payload == null ? Map.of() : payload);
        notifications.save(notification);
    }
}
