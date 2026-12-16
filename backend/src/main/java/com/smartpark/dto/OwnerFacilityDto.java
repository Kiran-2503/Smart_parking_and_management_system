package com.smartpark.dto;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Immutable DTO representing a parking facility in the owner portal.
 */
public final class OwnerFacilityDto {

    private final UUID id;
    private final UUID ownerId;
    private final String name;
    private final String description;
    private final String address;
    private final String locality;
    private final BigDecimal latitude;
    private final BigDecimal longitude;
    private final String approvalStatus;
    private final String operatingHoursJson;
    private final boolean is24Hours;
    private final int buildingCount;
    private final int totalSlots;
    private final int availableSlots;
    private final OffsetDateTime createdAt;
    private final OffsetDateTime updatedAt;

    public OwnerFacilityDto(UUID id, UUID ownerId, String name, String description,
                            String address, String locality, BigDecimal latitude, BigDecimal longitude,
                            String approvalStatus, String operatingHoursJson, boolean is24Hours,
                            int buildingCount, int totalSlots, int availableSlots,
                            OffsetDateTime createdAt, OffsetDateTime updatedAt) {
        this.id = id;
        this.ownerId = ownerId;
        this.name = name;
        this.description = description;
        this.address = address;
        this.locality = locality;
        this.latitude = latitude;
        this.longitude = longitude;
        this.approvalStatus = approvalStatus;
        this.operatingHoursJson = operatingHoursJson;
        this.is24Hours = is24Hours;
        this.buildingCount = buildingCount;
        this.totalSlots = totalSlots;
        this.availableSlots = availableSlots;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public UUID getId() { return id; }
    public UUID getOwnerId() { return ownerId; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public String getAddress() { return address; }
    public String getLocality() { return locality; }
    public BigDecimal getLatitude() { return latitude; }
    public BigDecimal getLongitude() { return longitude; }
    public String getApprovalStatus() { return approvalStatus; }
    public String getOperatingHoursJson() { return operatingHoursJson; }
    public boolean is24Hours() { return is24Hours; }
    public int getBuildingCount() { return buildingCount; }
    public int getTotalSlots() { return totalSlots; }
    public int getAvailableSlots() { return availableSlots; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public OffsetDateTime getUpdatedAt() { return updatedAt; }
}
