package com.smartpark.repository;

import com.smartpark.dto.FacilityReviewsSummaryDto;
import com.smartpark.dto.ReviewDto;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * JDBC repository for facility reviews, ratings, owner replies, and admin moderation.
 */
public class ReviewRepository {

    private final DatabaseConnectionProvider connectionProvider;

    public ReviewRepository() {
        this(new HikariConnectionProvider());
    }

    public ReviewRepository(DatabaseConnectionProvider connectionProvider) {
        this.connectionProvider = connectionProvider;
    }

    public FacilityReviewsSummaryDto getFacilityReviewsSummary(UUID facilityId) throws SQLException {
        String sql = baseSelectSql() + " WHERE r.facility_id = ? AND r.is_hidden = false ORDER BY r.created_at DESC";
        List<ReviewDto> reviews = new ArrayList<>();
        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setObject(1, facilityId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    reviews.add(mapRow(rs));
                }
            }
        }

        Map<Integer, Integer> dist = new LinkedHashMap<>();
        for (int i = 5; i >= 1; i--) dist.put(i, 0);
        int sum = 0;
        for (ReviewDto r : reviews) {
            sum += r.getRating();
            dist.put(r.getRating(), dist.getOrDefault(r.getRating(), 0) + 1);
        }
        double avg = reviews.isEmpty() ? 0.0 : Math.round((sum * 100.0) / reviews.size()) / 100.0;
        return new FacilityReviewsSummaryDto(avg, reviews.size(), dist, reviews);
    }

    public boolean hasCompletedReservation(UUID customerId, UUID facilityId, UUID reservationId) throws SQLException {
        String sql =
                "SELECT EXISTS (" +
                "  SELECT 1 FROM public.reservations " +
                "  WHERE id = ? AND customer_id = ? AND facility_id = ? AND status = 'COMPLETED'" +
                ")";
        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setObject(1, reservationId);
            ps.setObject(2, customerId);
            ps.setObject(3, facilityId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getBoolean(1);
            }
        }
    }

    public Optional<ReviewDto> findById(UUID reviewId) throws SQLException {
        String sql = baseSelectSql() + " WHERE r.id = ?";
        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setObject(1, reviewId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        }
    }

    public Optional<UUID> findFacilityOwnerIdByReview(UUID reviewId) throws SQLException {
        String sql =
                "SELECT pf.owner_id FROM public.reviews r " +
                "JOIN public.parking_facilities pf ON pf.id = r.facility_id " +
                "WHERE r.id = ?";
        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setObject(1, reviewId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(rs.getObject("owner_id", UUID.class)) : Optional.empty();
            }
        }
    }

    public ReviewDto createReview(UUID facilityId, UUID customerId, UUID reservationId, int rating, String comment)
            throws SQLException {
        String sql =
                "INSERT INTO public.reviews (facility_id, customer_id, reservation_id, rating, comment) " +
                "VALUES (?, ?, ?, ?, ?) RETURNING id";
        UUID newId;
        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setObject(1, facilityId);
            ps.setObject(2, customerId);
            ps.setObject(3, reservationId);
            ps.setInt(4, rating);
            if (comment == null || comment.isBlank()) ps.setNull(5, Types.VARCHAR);
            else ps.setString(5, comment.trim());
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                newId = rs.getObject("id", UUID.class);
            }
        }
        return findById(newId).orElseThrow(() -> new SQLException("Failed to reload review."));
    }

    public ReviewDto updateReview(UUID reviewId, int rating, String comment) throws SQLException {
        String sql = "UPDATE public.reviews SET rating = ?, comment = ? WHERE id = ?";
        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, rating);
            if (comment == null || comment.isBlank()) ps.setNull(2, Types.VARCHAR);
            else ps.setString(2, comment.trim());
            ps.setObject(3, reviewId);
            ps.executeUpdate();
        }
        return findById(reviewId).orElseThrow(() -> new SQLException("Failed to reload review."));
    }

    public boolean deleteReview(UUID reviewId) throws SQLException {
        String sql = "DELETE FROM public.reviews WHERE id = ?";
        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setObject(1, reviewId);
            return ps.executeUpdate() > 0;
        }
    }

    public List<ReviewDto> findByOwnerId(UUID ownerId, Integer ratingFilter) throws SQLException {
        String sql = baseSelectSql() + " WHERE pf.owner_id = ? AND r.is_hidden = false" +
                (ratingFilter != null ? " AND r.rating = ?" : "") +
                " ORDER BY r.created_at DESC";
        List<ReviewDto> list = new ArrayList<>();
        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setObject(1, ownerId);
            if (ratingFilter != null) ps.setInt(2, ratingFilter);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapRow(rs));
            }
        }
        return list;
    }

    public ReviewDto addOwnerReply(UUID reviewId, String reply) throws SQLException {
        String sql = "UPDATE public.reviews SET owner_reply = ?, owner_replied_at = now() WHERE id = ?";
        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, reply.trim());
            ps.setObject(2, reviewId);
            ps.executeUpdate();
        }
        return findById(reviewId).orElseThrow(() -> new SQLException("Failed to reload review."));
    }

    public List<ReviewDto> findAllForAdmin() throws SQLException {
        String sql = baseSelectSql() + " ORDER BY r.created_at DESC LIMIT 100";
        List<ReviewDto> list = new ArrayList<>();
        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(mapRow(rs));
        }
        return list;
    }

    public ReviewDto moderateReview(UUID reviewId, boolean hidden, String reason, UUID adminId) throws SQLException {
        String sql =
                "UPDATE public.reviews " +
                "SET is_hidden = ?, moderation_reason = ?, moderated_by = ?, moderated_at = now() " +
                "WHERE id = ?";
        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBoolean(1, hidden);
            if (reason == null || reason.isBlank()) ps.setNull(2, Types.VARCHAR);
            else ps.setString(2, reason.trim());
            ps.setObject(3, adminId);
            ps.setObject(4, reviewId);
            ps.executeUpdate();
        }
        return findById(reviewId).orElseThrow(() -> new SQLException("Failed to reload review."));
    }

    private static String baseSelectSql() {
        return "SELECT r.id, r.facility_id, pf.name AS facility_name, r.customer_id, " +
               "       p.full_name AS customer_name, r.reservation_id, r.rating, r.comment, " +
               "       r.owner_reply, r.owner_replied_at, r.is_hidden, r.moderation_reason, r.created_at " +
               "FROM public.reviews r " +
               "JOIN public.parking_facilities pf ON pf.id = r.facility_id " +
               "JOIN public.profiles p ON p.id = r.customer_id";
    }

    private static ReviewDto mapRow(ResultSet rs) throws SQLException {
        return new ReviewDto(
                rs.getObject("id", UUID.class),
                rs.getObject("facility_id", UUID.class),
                rs.getString("facility_name"),
                rs.getObject("customer_id", UUID.class),
                rs.getString("customer_name"),
                rs.getObject("reservation_id", UUID.class),
                rs.getInt("rating"),
                rs.getString("comment"),
                rs.getString("owner_reply"),
                rs.getObject("owner_replied_at", OffsetDateTime.class),
                rs.getBoolean("is_hidden"),
                rs.getString("moderation_reason"),
                rs.getObject("created_at", OffsetDateTime.class)
        );
    }
}
