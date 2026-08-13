package com.stockflow.service;

import com.stockflow.domain.enums.RoleName;
import com.stockflow.dto.response.NotificationResponse;
import com.stockflow.entity.Notification;
import com.stockflow.exception.ResourceNotFoundException;
import com.stockflow.exception.ErrorCode;
import com.stockflow.repository.NotificationRepository;
import com.stockflow.repository.UserRepository;

import java.util.Collection;
import java.util.List;

import org.springframework.data.domain.PageRequest;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Owns durable, user-scoped notification delivery.
 */
@Service
public class NotificationService {
    private final NotificationRepository notifications;
    private final UserRepository users;
    private final SimpMessagingTemplate messaging;

    public NotificationService(NotificationRepository notifications, UserRepository users, SimpMessagingTemplate messaging) {
        this.notifications = notifications;
        this.users = users;
        this.messaging = messaging;
    }

    /**
     * Returns a bounded list of recent notifications belonging to one user.
     *
     * @param userId identifier of the notification owner
     * @param limit  maximum number of notifications to return
     * @return notifications ordered from newest to oldest
     */
    @Transactional(readOnly = true)
    public List<NotificationResponse> recent(Long userId, int limit) {
        return notifications.findByUserIdOrderByCreatedAtDesc(userId, PageRequest.of(0, Math.min(Math.max(limit, 1), 100)))
                .stream().map(NotificationResponse::from).toList();
    }

    /**
     * Counts unread notifications belonging to one user.
     *
     * @param userId identifier of the notification owner
     * @return number of unread notifications
     */
    @Transactional(readOnly = true)
    public long unreadCount(Long userId) {
        return notifications.countByUserIdAndReadFalse(userId);
    }

    /**
     * Marks a user-owned notification as read.
     *
     * @param userId identifier of the notification owner
     * @param id     identifier of the notification to update
     * @return updated notification
     */
    @Transactional
    public NotificationResponse markRead(Long userId, Long id) {
        Notification value = notifications.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.NOTIFICATION_NOT_FOUND, "Notification not found"));
        value.markRead();
        return NotificationResponse.from(value);
    }

    /**
     * Persists and delivers a notification to every enabled user with a matching role.
     *
     * @param roles   roles whose enabled users should receive the notification
     * @param title   short notification title
     * @param message notification detail text
     * @param type    stable notification type
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void notifyRoles(Collection<RoleName> roles, String title, String message, String type) {
        users.findEnabledByAnyRole(roles).forEach(user -> {
            Notification saved = notifications.save(new Notification(user, title, message, type));
            messaging.convertAndSendToUser(user.getId().toString(), "/queue/notifications", NotificationResponse.from(saved));
        });
    }
}
