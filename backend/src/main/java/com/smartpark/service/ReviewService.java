package com.smartpark.service;

import com.smartpark.dto.FacilityReviewsSummaryDto;
import com.smartpark.dto.ReviewDto;
import com.smartpark.model.Profile;
import com.smartpark.model.UserRole;
import com.smartpark.repository.ReviewRepository;

import java.sql.SQLException;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.UUID;

/**
 * Business service for facility reviews, ratings, owner replies, and admin moderation.
 */
public class ReviewService {

    private final ReviewRepository repository;

    public ReviewService() {
        this(new ReviewRepository());
    }

    public ReviewService(ReviewRepository repository) {
        this.repository = repository;
    }

    public FacilityReviewsSummaryDto getFacilityReviews(UUID facilityId) throws SQLException {
        if (facilityId == null) {
            throw new IllegalArgumentException("Facility ID is required.");
        }
        return repository.getFacilityReviewsSummary(facilityId);
    }

    public ReviewDto createReview(Profile actor, UUID facilityId, UUID reservationId, int rating, String comment)
            throws SQLException {
        if (actor == null) throw new SecurityException("Authentication required.");
        if (facilityId == null || reservationId == null) {
            throw new IllegalArgumentException("facilityId and reservationId are required.");
        }
        validateRating(rating);

        if (!repository.hasCompletedReservation(actor.getId(), facilityId, reservationId)) {
            throw new SecurityException("Only customers with a completed reservation at this facility can submit a review.");
        }
        return repository.createReview(facilityId, actor.getId(), reservationId, rating, comment);
    }

    public ReviewDto updateReview(Profile actor, UUID reviewId, int rating, String comment) throws SQLException {
        if (actor == null) throw new SecurityException("Authentication required.");
        validateRating(rating);
        ReviewDto existing = repository.findById(reviewId)
                .orElseThrow(() -> new NoSuchElementException("Review not found."));
        if (!actor.getId().equals(existing.getCustomerId())) {
            throw new SecurityException("You can only edit your own review.");
        }
        return repository.updateReview(reviewId, rating, comment);
    }

    public void deleteReview(Profile actor, UUID reviewId) throws SQLException {
        if (actor == null) throw new SecurityException("Authentication required.");
        ReviewDto existing = repository.findById(reviewId)
                .orElseThrow(() -> new NoSuchElementException("Review not found."));
        if (actor.getRole() != UserRole.ADMIN && !actor.getId().equals(existing.getCustomerId())) {
            throw new SecurityException("You can only delete your own review.");
        }
        repository.deleteReview(reviewId);
    }

    public List<ReviewDto> listOwnerReviews(Profile actor, Integer ratingFilter) throws SQLException {
        if (actor == null || (actor.getRole() != UserRole.OWNER && actor.getRole() != UserRole.ADMIN)) {
            throw new SecurityException("Owner or administrator access required.");
        }
        if (ratingFilter != null && (ratingFilter < 1 || ratingFilter > 5)) {
            throw new IllegalArgumentException("Rating filter must be between 1 and 5.");
        }
        return repository.findByOwnerId(actor.getId(), ratingFilter);
    }

    public ReviewDto replyToReview(Profile actor, UUID reviewId, String reply) throws SQLException {
        if (actor == null || (actor.getRole() != UserRole.OWNER && actor.getRole() != UserRole.ADMIN)) {
            throw new SecurityException("Owner or administrator access required.");
        }
        if (reply == null || reply.isBlank()) {
            throw new IllegalArgumentException("Reply text is required.");
        }
        UUID ownerId = repository.findFacilityOwnerIdByReview(reviewId)
                .orElseThrow(() -> new NoSuchElementException("Review not found."));
        if (actor.getRole() != UserRole.ADMIN && !actor.getId().equals(ownerId)) {
            throw new SecurityException("You can only reply to reviews for your own facilities.");
        }
        return repository.addOwnerReply(reviewId, reply);
    }

    public List<ReviewDto> listAllForAdmin(Profile actor) throws SQLException {
        requireAdmin(actor);
        return repository.findAllForAdmin();
    }

    public ReviewDto moderateReview(Profile actor, UUID reviewId, boolean hide, String reason) throws SQLException {
        requireAdmin(actor);
        if (hide && (reason == null || reason.isBlank())) {
            throw new IllegalArgumentException("Moderation reason is required when hiding a review.");
        }
        repository.findById(reviewId)
                .orElseThrow(() -> new NoSuchElementException("Review not found."));
        return repository.moderateReview(reviewId, hide, reason, actor.getId());
    }

    private static void requireAdmin(Profile actor) {
        if (actor == null || actor.getRole() != UserRole.ADMIN) {
            throw new SecurityException("Administrator access required.");
        }
    }

    private static void validateRating(int rating) {
        if (rating < 1 || rating > 5) {
            throw new IllegalArgumentException("Rating must be between 1 and 5.");
        }
    }
}
