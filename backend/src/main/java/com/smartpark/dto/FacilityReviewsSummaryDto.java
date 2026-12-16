package com.smartpark.dto;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Immutable DTO for a facility's rating summary, distribution, and reviews.
 */
public final class FacilityReviewsSummaryDto {

    private final double averageRating;
    private final int totalReviews;
    private final Map<Integer, Integer> distribution;
    private final List<ReviewDto> reviews;

    public FacilityReviewsSummaryDto(double averageRating, int totalReviews,
                                     Map<Integer, Integer> distribution, List<ReviewDto> reviews) {
        this.averageRating = averageRating;
        this.totalReviews = totalReviews;
        this.distribution = Collections.unmodifiableMap(new LinkedHashMap<>(distribution));
        this.reviews = Collections.unmodifiableList(reviews);
    }

    public double getAverageRating() { return averageRating; }
    public int getTotalReviews() { return totalReviews; }
    public Map<Integer, Integer> getDistribution() { return distribution; }
    public List<ReviewDto> getReviews() { return reviews; }
}
