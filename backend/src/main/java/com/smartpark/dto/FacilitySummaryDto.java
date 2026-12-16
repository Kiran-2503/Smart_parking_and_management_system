package com.smartpark.dto;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Immutable summary DTO for public facility discovery and search results.
 */
public final class FacilitySummaryDto {

    private final UUID id;
    private final String name;
    private final String address;
    private final String locality;
    private final BigDecimal latitude;
    private final BigDecimal longitude;
    private final boolean is24Hours;
    private final int totalSlots;
    private final int availableSlots;
    private final int evSlots;
    private final int accessibleSlots;
    private final Double distanceKm;

    public FacilitySummaryDto(UUID id, String name, String address, String locality,
                              BigDecimal latitude, BigDecimal longitude, boolean is24Hours,
                              int totalSlots, int availableSlots, int evSlots,
                              int accessibleSlots, Double distanceKm) {
        this.id = id;
        this.name = name;
        this.address = address;
        this.locality = locality;
        this.latitude = latitude;
        this.longitude = longitude;
        this.is24Hours = is24Hours;
        this.totalSlots = totalSlots;
        this.availableSlots = availableSlots;
        this.evSlots = evSlots;
        this.accessibleSlots = accessibleSlots;
        this.distanceKm = distanceKm;
    }

    public UUID getId() { return id; }
    public String getName() { return name; }
    public String getAddress() { return address; }
    public String getLocality() { return locality; }
    public BigDecimal getLatitude() { return latitude; }
    public BigDecimal getLongitude() { return longitude; }
    public boolean is24Hours() { return is24Hours; }
    public int getTotalSlots() { return totalSlots; }
    public int getAvailableSlots() { return availableSlots; }
    public int getEvSlots() { return evSlots; }
    public int getAccessibleSlots() { return accessibleSlots; }
    public Double getDistanceKm() { return distanceKm; }
}
