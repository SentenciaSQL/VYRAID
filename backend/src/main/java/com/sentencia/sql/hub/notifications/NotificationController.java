package com.sentencia.sql.hub.notifications;

import com.sentencia.sql.hub.infrastructure.http.PageResponse;
import com.sentencia.sql.hub.infrastructure.security.UserPrincipal;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/notifications")
@Tag(name = "Notifications")
public class NotificationController {

    private final NotificationService notifications;

    public NotificationController(NotificationService notifications) {
        this.notifications = notifications;
    }

    @GetMapping
    public PageResponse<Notification> list(@AuthenticationPrincipal UserPrincipal principal,
                                           @RequestParam(defaultValue = "0") int page,
                                           @RequestParam(defaultValue = "20") int size) {
        return notifications.list(principal.id(), PageRequest.of(page, Math.min(size, 50)));
    }

    @PostMapping("/{id}/read")
    public Notification read(@AuthenticationPrincipal UserPrincipal principal, @PathVariable java.util.UUID id) {
        return notifications.markRead(principal.id(), id);
    }
}
