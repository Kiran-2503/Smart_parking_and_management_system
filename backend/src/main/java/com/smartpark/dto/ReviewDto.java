package com.smartpark.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Immutable DTO representing a facility review.
 */
public final class ReviewDto {

    private final UUID id;
    private final UUID facilityId;
    private final String facilityName;
    private final UUID customerId;
    private final String customerName;
    private final UUID reservationId;
    private final int rating;
    private final String comment;
    private final String ownerReply;
    private final OffsetDateTime ownerRepliedAt;
    private final boolean isHidden;
    private final String moderationReason;
    private final OffsetDateTime createdAt;

    public ReviewDto(UUID id, UUID facilityId, String facilityName, UUID customerId,
                     String customerName, UUID reservationId, int rating, String comment,
                     String ownerReply, OffsetDateTime ownerRepliedAt, boolean isHidden,
                     String moderationReason, OffsetDateTime createdAt) {
        this.id = id;
        this.facilityId = facilityId;
        this.facilityName = facilityName;
        this.customerId = customerId;
        this.customerName = customerName;
        this.reservationId = reservationId;
        this.rating = rating;
        this.comment = comment;
        this.ownerReply = ownerReply;
        this.ownerRepliedAt = ownerRepliedAt;
        this.isHidden = isHidden;
        this.moderationReason = moderationReason;
        this.createdAt = createdAt;
    }

    public UUID getId() { return id; }
    public UUID getFacilityId() { return facilityId; }
    public String getFacilityName() { return facilityName; }
    public UUID getCustomerId() { return customerId; }
    public String getCustomerName() { return customerName; }
    public UUID getReservationId() { return reservationId; }
    public int getRating() { return rating; }
    public String getComment() { return comment; }
    public String getOwnerReply() { return ownerReply; }
    public OffsetDateTime getOwnerRepliedAt() { return ownerRepliedAt; }
    public boolean isHidden() { return isHidden; }
    public String getModerationReason() { return moderationReason; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
}
