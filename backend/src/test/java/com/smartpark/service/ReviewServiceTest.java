package com.smartpark.service;

import com.smartpark.dto.FacilityReviewsSummaryDto;
import com.smartpark.dto.ReviewDto;
import com.smartpark.model.Profile;
import com.smartpark.model.UserRole;
import com.smartpark.repository.ReviewRepository;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReviewServiceTest {

    private static final UUID CUST_A = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID CUST_B = UUID.fromString("22222222-2222-2222-2222-222222222222");
    private static final UUID OWNER_A = UUID.fromString("33333333-3333-3333-3333-333333333333");
    private static final UUID ADMIN_ID = UUID.fromString("44444444-4444-4444-4444-444444444444");
    private static final UUID FAC_ID = UUID.fromString("55555555-5555-5555-5555-555555555555");
    private static final UUID RES_ID = UUID.fromString("66666666-6666-6666-6666-666666666666");

    private static Profile customerA() {
        return new Profile(CUST_A, UserRole.CUSTOMER, "Cust A", null, null, OffsetDateTime.now(), OffsetDateTime.now());
    }

    private static Profile customerB() {
        return new Profile(CUST_B, UserRole.CUSTOMER, "Cust B", null, null, OffsetDateTime.now(), OffsetDateTime.now());
    }

    private static Profile ownerA() {
        return new Profile(OWNER_A, UserRole.OWNER, "Owner A", null, null, OffsetDateTime.now(), OffsetDateTime.now());
    }

    private static Profile admin() {
        return new Profile(ADMIN_ID, UserRole.ADMIN, "Admin", null, null, OffsetDateTime.now(), OffsetDateTime.now());
    }

    @Test
    void reviewEligibilityEditingModerationAndOwnerReply() throws SQLException {
        InMemoryReviewRepo repo = new InMemoryReviewRepo();
        ReviewService service = new ReviewService(repo);

        // Customer B has no completed reservation
        assertThrows(SecurityException.class, () ->
                service.createReview(customerB(), FAC_ID, RES_ID, 5, "Great"));

        // Invalid rating
        assertThrows(IllegalArgumentException.class, () ->
                service.createReview(customerA(), FAC_ID, RES_ID, 6, "Too high"));

        // Customer A creates review
        ReviewDto created = service.createReview(customerA(), FAC_ID, RES_ID, 5, "Clean and safe");
        assertEquals(5, created.getRating());

        // Customer B cannot edit or delete
        assertThrows(SecurityException.class, () ->
                service.updateReview(customerB(), created.getId(), 1, "Spam"));
        assertThrows(SecurityException.class, () ->
                service.deleteReview(customerB(), created.getId()));

        // Owner replies
        ReviewDto replied = service.replyToReview(ownerA(), created.getId(), "Thank you!");
        assertEquals("Thank you!", replied.getOwnerReply());

        // Admin hides and restores
        assertThrows(IllegalArgumentException.class, () ->
                service.moderateReview(admin(), created.getId(), true, " "));
        ReviewDto hidden = service.moderateReview(admin(), created.getId(), true, "Inappropriate");
        assertTrue(hidden.isHidden());
        ReviewDto restored = service.moderateReview(admin(), created.getId(), false, null);
        assertFalse(restored.isHidden());
    }

    private static final class InMemoryReviewRepo extends ReviewRepository {
        private final Map<UUID, ReviewDto> store = new LinkedHashMap<>();

        InMemoryReviewRepo() { super(null); }

        @Override
        public boolean hasCompletedReservation(UUID customerId, UUID facilityId, UUID reservationId) {
            return CUST_A.equals(customerId) && FAC_ID.equals(facilityId) && RES_ID.equals(reservationId);
        }

        @Override
        public ReviewDto createReview(UUID facilityId, UUID customerId, UUID reservationId, int rating, String comment) {
            UUID id = UUID.randomUUID();
            ReviewDto dto = new ReviewDto(id, facilityId, "Central Hub", customerId, "Cust A",
                    reservationId, rating, comment, null, null, false, null, OffsetDateTime.now());
            store.put(id, dto);
            return dto;
        }

        @Override
        public Optional<ReviewDto> findById(UUID reviewId) {
            return Optional.ofNullable(store.get(reviewId));
        }

        @Override
        public Optional<UUID> findFacilityOwnerIdByReview(UUID reviewId) {
            return store.containsKey(reviewId) ? Optional.of(OWNER_A) : Optional.empty();
        }

        @Override
        public ReviewDto addOwnerReply(UUID reviewId, String reply) {
            ReviewDto old = store.get(reviewId);
            ReviewDto updated = new ReviewDto(old.getId(), old.getFacilityId(), old.getFacilityName(),
                    old.getCustomerId(), old.getCustomerName(), old.getReservationId(), old.getRating(),
                    old.getComment(), reply, OffsetDateTime.now(), old.isHidden(), old.getModerationReason(),
                    old.getCreatedAt());
            store.put(reviewId, updated);
            return updated;
        }

        @Override
        public ReviewDto moderateReview(UUID reviewId, boolean hidden, String reason, UUID adminId) {
            ReviewDto old = store.get(reviewId);
            ReviewDto updated = new ReviewDto(old.getId(), old.getFacilityId(), old.getFacilityName(),
                    old.getCustomerId(), old.getCustomerName(), old.getReservationId(), old.getRating(),
                    old.getComment(), old.getOwnerReply(), old.getOwnerRepliedAt(), hidden, reason,
                    old.getCreatedAt());
            store.put(reviewId, updated);
            return updated;
        }

        @Override
        public FacilityReviewsSummaryDto getFacilityReviewsSummary(UUID facilityId) {
            return new FacilityReviewsSummaryDto(0.0, 0, Map.of(), List.of());
        }
    }
}
