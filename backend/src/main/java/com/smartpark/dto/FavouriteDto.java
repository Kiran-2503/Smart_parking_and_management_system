package com.smartpark.dto;

import java.util.UUID;

/**
 * Immutable DTO representing a customer's saved favourite facility.
 */
public final class FavouriteDto {

    private final UUID id;
    private final UUID facilityId;
    private final String facilityName;
    private final String address;
    private final String locality;
    private final int availableSlots;
    private final int totalSlots;

    public FavouriteDto(UUID id, UUID facilityId, String facilityName, String address,
                        String locality, int availableSlots, int totalSlots) {
        this.id = id;
        this.facilityId = facilityId;
        this.facilityName = facilityName;
        this.address = address;
        this.locality = locality;
        this.availableSlots = availableSlots;
        this.totalSlots = totalSlots;
    }

    public UUID getId() { return id; }
    public UUID getFacilityId() { return facilityId; }
    public String getFacilityName() { return facilityName; }
    public String getAddress() { return address; }
    public String getLocality() { return locality; }
    public int getAvailableSlots() { return availableSlots; }
    public int getTotalSlots() { return totalSlots; }
}
