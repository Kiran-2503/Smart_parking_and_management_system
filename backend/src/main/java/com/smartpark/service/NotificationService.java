package com.smartpark.service;

import com.smartpark.dto.NotificationDto;
import com.smartpark.model.Profile;
import com.smartpark.repository.NotificationRepository;

import java.sql.SQLException;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Reusable service for in-app notifications with duplicate prevention and user isolation.
 */
public class NotificationService {

    private static final Logger LOGGER = Logger.getLogger(NotificationService.class.getName());
    private static final Set<String> VALID_CATEGORIES = Set.of(
            "RESERVATION", "PAYMENT", "FACILITY", "REVIEW", "SYSTEM"
    );

    private final NotificationRepository repository;

    public NotificationService() {
        this(new NotificationRepository());
    }

    public NotificationService(NotificationRepository repository) {
        this.repository = repository;
    }

    /**
     * Sends an in-app notification safely without breaking core workflows if delivery fails.
     */
    public void notifySafely(UUID userId, String category, String title,
                             String message, String targetUrl, String dedupeKey) {
        if (userId == null || title == null || title.isBlank() || message == null || message.isBlank()) {
            return;
        }
        String normCategory = category == null ? "SYSTEM" : category.trim().toUpperCase();
        if (!VALID_CATEGORIES.contains(normCategory)) {
            normCategory = "SYSTEM";
        }
        try {
            repository.createIfNotDuplicate(userId, normCategory, title.trim(), message.trim(), targetUrl, dedupeKey);
        } catch (Exception ex) {
            LOGGER.log(Level.WARNING, "Failed to deliver in-app notification for user " + userId, ex);
        }
    }

    public List<NotificationDto> listMyNotifications(Profile actor, String category) throws SQLException {
        requireAuth(actor);
        String normCat = null;
        if (category != null && !category.isBlank()) {
            normCat = category.trim().toUpperCase();
            if (!VALID_CATEGORIES.contains(normCat)) {
                throw new IllegalArgumentException("Unsupported notification category: " + normCat);
            }
        }
        return repository.findByUserId(actor.getId(), normCat);
    }

    public int getUnreadCount(Profile actor) throws SQLException {
        requireAuth(actor);
        return repository.countUnread(actor.getId());
    }

    public void markAsRead(Profile actor, UUID notificationId) throws SQLException {
        requireAuth(actor);
        NotificationDto dto = repository.findById(notificationId)
                .orElseThrow(() -> new NoSuchElementException("Notification not found."));
        if (!actor.getId().equals(dto.getUserId())) {
            throw new SecurityException("You can only modify your own notifications.");
        }
        repository.markAsRead(notificationId);
    }

    public void markAllAsRead(Profile actor) throws SQLException {
        requireAuth(actor);
        repository.markAllAsRead(actor.getId());
    }

    public void deleteNotification(Profile actor, UUID notificationId) throws SQLException {
        requireAuth(actor);
        NotificationDto dto = repository.findById(notificationId)
                .orElseThrow(() -> new NoSuchElementException("Notification not found."));
        if (!actor.getId().equals(dto.getUserId())) {
            throw new SecurityException("You can only delete your own notifications.");
        }
        repository.deleteNotification(notificationId);
    }

    private static void requireAuth(Profile actor) {
        if (actor == null) {
            throw new SecurityException("Authentication required.");
        }
    }
}
