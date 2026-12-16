package com.smartpark.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Immutable DTO representing an in-app notification.
 */
public final class NotificationDto {

    private final UUID id;
    private final UUID userId;
    private final String category;
    private final String title;
    private final String message;
    private final String targetUrl;
    private final boolean isRead;
    private final OffsetDateTime readAt;
    private final OffsetDateTime createdAt;

    public NotificationDto(UUID id, UUID userId, String category, String title,
                           String message, String targetUrl, boolean isRead,
                           OffsetDateTime readAt, OffsetDateTime createdAt) {
        this.id = id;
        this.userId = userId;
        this.category = category;
        this.title = title;
        this.message = message;
        this.targetUrl = targetUrl;
        this.isRead = isRead;
        this.readAt = readAt;
        this.createdAt = createdAt;
    }

    public UUID getId() { return id; }
    public UUID getUserId() { return userId; }
    public String getCategory() { return category; }
    public String getTitle() { return title; }
    public String getMessage() { return message; }
    public String getTargetUrl() { return targetUrl; }
    public boolean isRead() { return isRead; }
    public OffsetDateTime getReadAt() { return readAt; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
}
