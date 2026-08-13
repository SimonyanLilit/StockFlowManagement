package com.stockflow.dto.response;

import com.stockflow.entity.Notification;

import java.time.Instant;

/**
 * Notification API and user-queue payload.
 */
public record NotificationResponse(Long id, String title, String message, String type, boolean read,
                                   Instant createdAt) {
    public static NotificationResponse from(Notification value) {
        return new NotificationResponse(value.getId(), value.getTitle(), value.getMessage(), value.getType(), value.isRead(), value.getCreatedAt());
    }
}
