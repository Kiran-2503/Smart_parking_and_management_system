package com.smartpark.service;

import com.smartpark.dto.FacilityRecommendationDto;
import com.smartpark.repository.RecommendationRepository;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Transparent weighted parking recommendation engine.
 * Weights (0-100):
 *   - Distance: 35 pts
 *   - Availability: 30 pts
 *   - Rating: 20 pts
 *   - Feature compatibility (EV / Accessible): 15 pts
 */
public class RecommendationService {

    private final RecommendationRepository repository;

    public RecommendationService() {
        this(new RecommendationRepository());
    }

    public RecommendationService(RecommendationRepository repository) {
        this.repository = repository;
    }

    public List<FacilityRecommendationDto> recommend(
            Double lat, Double lng, boolean evOnly, boolean accessibleOnly,
            String vehicleType, int limit) throws SQLException {
        if ((lat != null && lng == null) || (lat == null && lng != null)) {
            throw new IllegalArgumentException("Both lat and lng must be provided together.");
        }
        if (lat != null && (lat < -90.0 || lat > 90.0)) {
            throw new IllegalArgumentException("Latitude must be between -90 and 90.");
        }
        if (lng != null && (lng < -180.0 || lng > 180.0)) {
            throw new IllegalArgumentException("Longitude must be between -180 and 180.");
        }
        int safeLimit = Math.max(1, Math.min(limit, 20));

        List<RecommendationRepository.CandidateFacility> candidates =
                repository.findCandidates(lat, lng, vehicleType);

        List<FacilityRecommendationDto> scored = new ArrayList<>();
        for (RecommendationRepository.CandidateFacility c : candidates) {
            if (c.availableSlots <= 0) continue;
            if (evOnly && c.evSlots <= 0) continue;
            if (accessibleOnly && c.accessibleSlots <= 0) continue;

            List<String> reasons = new ArrayList<>();

            // 1. Distance (35 pts)
            double distScore;
            if (c.distanceKm != null) {
                distScore = Math.max(0.0, 35.0 * (1.0 - (c.distanceKm / 25.0)));
                reasons.add(String.format(Locale.US, "%.1f km away", c.distanceKm));
            } else {
                distScore = 17.5;
            }

            // 2. Availability (30 pts)
            double availRatio = c.totalSlots > 0 ? (double) c.availableSlots / c.totalSlots : 0.0;
            double availScore = Math.min(30.0, availRatio * 30.0);
            reasons.add(c.availableSlots + " available slots");

            // 3. Rating (20 pts)
            double ratingScore;
            if (c.reviewCount > 0) {
                ratingScore = (c.averageRating / 5.0) * 20.0;
                reasons.add(String.format(Locale.US, "Rated %.1f/5 (%d reviews)", c.averageRating, c.reviewCount));
            } else {
                ratingScore = 10.0;
            }

            // 4. Feature compatibility (15 pts)
            double featureScore = 0.0;
            if (!evOnly && !accessibleOnly) {
                featureScore = 15.0;
            } else {
                if (evOnly && c.evSlots > 0) {
                    featureScore += accessibleOnly ? 7.5 : 15.0;
                    reasons.add(c.evSlots + " EV slots ready");
                }
                if (accessibleOnly && c.accessibleSlots > 0) {
                    featureScore += evOnly ? 7.5 : 15.0;
                    reasons.add(c.accessibleSlots + " accessible slots");
                }
            }

            double totalScore = Math.round((distScore + availScore + ratingScore + featureScore) * 100.0) / 100.0;
            scored.add(new FacilityRecommendationDto(
                    c.id, c.name, c.address, c.locality, c.latitude, c.longitude,
                    c.availableSlots, c.totalSlots, c.evSlots, c.accessibleSlots,
                    c.averageRating, c.reviewCount, c.distanceKm, totalScore, false, reasons
            ));
        }

        scored.sort(Comparator.comparingDouble(FacilityRecommendationDto::getScore).reversed());

        List<FacilityRecommendationDto> result = new ArrayList<>();
        for (int i = 0; i < Math.min(safeLimit, scored.size()); i++) {
            FacilityRecommendationDto f = scored.get(i);
            result.add(new FacilityRecommendationDto(
                    f.getFacilityId(), f.getName(), f.getAddress(), f.getLocality(),
                    f.getLatitude(), f.getLongitude(), f.getAvailableSlots(), f.getTotalSlots(),
                    f.getEvSlots(), f.getAccessibleSlots(), f.getAverageRating(), f.getReviewCount(),
                    f.getDistanceKm(), f.getScore(), i == 0, f.getReasons()
            ));
        }
        return result;
    }
}
