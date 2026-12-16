package com.smartpark.repository;

import com.smartpark.dto.NotificationDto;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * JDBC repository for per-user in-app notifications.
 */
public class NotificationRepository {

    private final DatabaseConnectionProvider connectionProvider;

    public NotificationRepository() {
        this(new HikariConnectionProvider());
    }

    public NotificationRepository(DatabaseConnectionProvider connectionProvider) {
        this.connectionProvider = connectionProvider;
    }

    public void createIfNotDuplicate(UUID userId, String category, String title,
                                     String message, String targetUrl, String dedupeKey) throws SQLException {
        String sql =
                "INSERT INTO public.notifications (user_id, category, title, message, target_url, dedupe_key) " +
                "VALUES (?, ?, ?, ?, ?, ?) " +
                "ON CONFLICT (user_id, dedupe_key) WHERE dedupe_key IS NOT NULL DO NOTHING";
        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setObject(1, userId);
            ps.setString(2, category);
            ps.setString(3, title);
            ps.setString(4, message);
            if (targetUrl == null || targetUrl.isBlank()) ps.setNull(5, Types.VARCHAR);
            else ps.setString(5, targetUrl);
            if (dedupeKey == null || dedupeKey.isBlank()) ps.setNull(6, Types.VARCHAR);
            else ps.setString(6, dedupeKey);
            ps.executeUpdate();
        }
    }

    public List<NotificationDto> findByUserId(UUID userId, String category) throws SQLException {
        String sql =
                "SELECT id, user_id, category, title, message, target_url, is_read, read_at, created_at " +
                "FROM public.notifications WHERE user_id = ?" +
                (category != null ? " AND category = ?" : "") +
                " ORDER BY created_at DESC LIMIT 50";
        List<NotificationDto> list = new ArrayList<>();
        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setObject(1, userId);
            if (category != null) ps.setString(2, category);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapRow(rs));
            }
        }
        return list;
    }

    public int countUnread(UUID userId) throws SQLException {
        String sql = "SELECT COUNT(id)::int FROM public.notifications WHERE user_id = ? AND is_read = false";
        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setObject(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    public Optional<NotificationDto> findById(UUID notificationId) throws SQLException {
        String sql =
                "SELECT id, user_id, category, title, message, target_url, is_read, read_at, created_at " +
                "FROM public.notifications WHERE id = ?";
        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setObject(1, notificationId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        }
    }

    public void markAsRead(UUID notificationId) throws SQLException {
        String sql = "UPDATE public.notifications SET is_read = true, read_at = now() WHERE id = ? AND is_read = false";
        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setObject(1, notificationId);
            ps.executeUpdate();
        }
    }

    public void markAllAsRead(UUID userId) throws SQLException {
        String sql = "UPDATE public.notifications SET is_read = true, read_at = now() WHERE user_id = ? AND is_read = false";
        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setObject(1, userId);
            ps.executeUpdate();
        }
    }

    public boolean deleteNotification(UUID notificationId) throws SQLException {
        String sql = "DELETE FROM public.notifications WHERE id = ?";
        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setObject(1, notificationId);
            return ps.executeUpdate() > 0;
        }
    }

    private static NotificationDto mapRow(ResultSet rs) throws SQLException {
        return new NotificationDto(
                rs.getObject("id", UUID.class),
                rs.getObject("user_id", UUID.class),
                rs.getString("category"),
                rs.getString("title"),
                rs.getString("message"),
                rs.getString("target_url"),
                rs.getBoolean("is_read"),
                rs.getObject("read_at", OffsetDateTime.class),
                rs.getObject("created_at", OffsetDateTime.class)
        );
    }
}
