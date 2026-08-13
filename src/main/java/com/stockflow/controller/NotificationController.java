package com.stockflow.controller;

import com.stockflow.dto.response.NotificationResponse;
import com.stockflow.service.NotificationService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

import java.util.List;
import java.util.Map;

import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.*;

/**
 * Exposes the authenticated user's durable notification inbox.
 */
@RestController
@RequestMapping("/api/v1/notifications")
@Tag(name = "Notifications")
@SecurityRequirement(name = "bearerAuth")
public class NotificationController {
    private final NotificationService service;

    public NotificationController(NotificationService service) {
        this.service = service;
    }

    /**
     * Returns the authenticated user's most recent notifications.
     *
     * @param auth  authenticated JWT principal
     * @param limit maximum number of notifications to return
     * @return notifications ordered from newest to oldest
     */
    @GetMapping
    public List<NotificationResponse> recent(JwtAuthenticationToken auth, @RequestParam(defaultValue = "20") int limit) {
        return service.recent(id(auth), limit);
    }

    /**
     * Returns the authenticated user's unread-notification count.
     *
     * @param auth authenticated JWT principal
     * @return response containing the unread count
     */
    @GetMapping("/unread-count")
    public Map<String, Long> unreadCount(JwtAuthenticationToken auth) {
        return Map.of("count", service.unreadCount(id(auth)));
    }

    /**
     * Marks one notification owned by the authenticated user as read.
     *
     * @param auth           authenticated JWT principal
     * @param notificationId identifier of the notification to update
     * @return updated notification
     */
    @PostMapping("/{notificationId}/read")
    public NotificationResponse markRead(JwtAuthenticationToken auth, @PathVariable Long notificationId) {
        return service.markRead(id(auth), notificationId);
    }

    private Long id(JwtAuthenticationToken auth) {
        return Long.parseLong(auth.getName());
    }
}
