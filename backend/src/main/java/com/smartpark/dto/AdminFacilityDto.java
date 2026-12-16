package com.smartpark.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Immutable DTO representing a parking facility and its owner details for admin review.
 */
public final class AdminFacilityDto {

    private final UUID id;
    private final UUID ownerId;
    private final String ownerName;
    private final String ownerPhone;
    private final String name;
    private final String description;
    private final String address;
    private final String locality;
    private final String approvalStatus;
    private final boolean is24Hours;
    private final OffsetDateTime createdAt;
    private final OffsetDateTime updatedAt;

    public AdminFacilityDto(UUID id, UUID ownerId, String ownerName, String ownerPhone,
                            String name, String description, String address, String locality,
                            String approvalStatus, boolean is24Hours,
                            OffsetDateTime createdAt, OffsetDateTime updatedAt) {
        this.id = id;
        this.ownerId = ownerId;
        this.ownerName = ownerName;
        this.ownerPhone = ownerPhone;
        this.name = name;
        this.description = description;
        this.address = address;
        this.locality = locality;
        this.approvalStatus = approvalStatus;
        this.is24Hours = is24Hours;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public UUID getId() { return id; }
    public UUID getOwnerId() { return ownerId; }
    public String getOwnerName() { return ownerName; }
    public String getOwnerPhone() { return ownerPhone; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public String getAddress() { return address; }
    public String getLocality() { return locality; }
    public String getApprovalStatus() { return approvalStatus; }
    public boolean is24Hours() { return is24Hours; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public OffsetDateTime getUpdatedAt() { return updatedAt; }
}
