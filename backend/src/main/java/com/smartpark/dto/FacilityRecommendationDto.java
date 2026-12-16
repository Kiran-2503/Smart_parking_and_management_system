package com.smartpark.dto;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * Immutable DTO representing a ranked parking facility recommendation with explanation.
 */
public final class FacilityRecommendationDto {

    private final UUID facilityId;
    private final String name;
    private final String address;
    private final String locality;
    private final BigDecimal latitude;
    private final BigDecimal longitude;
    private final int availableSlots;
    private final int totalSlots;
    private final int evSlots;
    private final int accessibleSlots;
    private final double averageRating;
    private final int reviewCount;
    private final Double distanceKm;
    private final double score;
    private final boolean bestMatch;
    private final List<String> reasons;

    public FacilityRecommendationDto(UUID facilityId, String name, String address, String locality,
                                       BigDecimal latitude, BigDecimal longitude,
                                       int availableSlots, int totalSlots, int evSlots, int accessibleSlots,
                                       double averageRating, int reviewCount, Double distanceKm,
                                       double score, boolean bestMatch, List<String> reasons) {
        this.facilityId = facilityId;
        this.name = name;
        this.address = address;
        this.locality = locality;
        this.latitude = latitude;
        this.longitude = longitude;
        this.availableSlots = availableSlots;
        this.totalSlots = totalSlots;
        this.evSlots = evSlots;
        this.accessibleSlots = accessibleSlots;
        this.averageRating = averageRating;
        this.reviewCount = reviewCount;
        this.distanceKm = distanceKm;
        this.score = score;
        this.bestMatch = bestMatch;
        this.reasons = Collections.unmodifiableList(reasons);
    }

    public UUID getFacilityId() { return facilityId; }
    public String getName() { return name; }
    public String getAddress() { return address; }
    public String getLocality() { return locality; }
    public BigDecimal getLatitude() { return latitude; }
    public BigDecimal getLongitude() { return longitude; }
    public int getAvailableSlots() { return availableSlots; }
    public int getTotalSlots() { return totalSlots; }
    public int getEvSlots() { return evSlots; }
    public int getAccessibleSlots() { return accessibleSlots; }
    public double getAverageRating() { return averageRating; }
    public int getReviewCount() { return reviewCount; }
    public Double getDistanceKm() { return distanceKm; }
    public double getScore() { return score; }
    public boolean isBestMatch() { return bestMatch; }
    public List<String> getReasons() { return reasons; }
}
