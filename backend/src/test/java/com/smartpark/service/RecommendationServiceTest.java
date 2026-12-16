package com.smartpark.service;

import com.smartpark.dto.FacilityRecommendationDto;
import com.smartpark.repository.RecommendationRepository;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RecommendationServiceTest {

    @Test
    void ranksCloserHigherRatedAvailableFacilityFirst() throws SQLException {
        RecommendationRepository repo = new RecommendationRepository(null) {
            @Override
            public List<CandidateFacility> findCandidates(Double lat, Double lng, String vehicleType) {
                return List.of(
                        new CandidateFacility(UUID.randomUUID(), "Far Lot", "Addr 1", "Loc",
                                new BigDecimal("12.90"), new BigDecimal("77.50"),
                                20, 4, 0, 0, 3.0, 2, 18.0),
                        new CandidateFacility(UUID.randomUUID(), "Best Hub", "Addr 2", "Loc",
                                new BigDecimal("12.97"), new BigDecimal("77.59"),
                                20, 18, 4, 2, 4.8, 15, 1.2),
                        new CandidateFacility(UUID.randomUUID(), "Full Lot", "Addr 3", "Loc",
                                new BigDecimal("12.97"), new BigDecimal("77.59"),
                                20, 0, 0, 0, 5.0, 10, 0.5)
                );
            }
        };

        RecommendationService service = new RecommendationService(repo);
        List<FacilityRecommendationDto> results = service.recommend(12.97, 77.59, false, false, null, 5);

        // Full Lot (0 available) is excluded
        assertEquals(2, results.size());
        assertEquals("Best Hub", results.get(0).getName());
        assertTrue(results.get(0).isBestMatch());
        assertFalse(results.get(1).isBestMatch());
        assertTrue(results.get(0).getReasons().stream().anyMatch(r -> r.contains("1.2 km away")));
    }

    @Test
    void filtersByEvAndRejectsInvalidCoordinates() throws SQLException {
        RecommendationRepository repo = new RecommendationRepository(null) {
            @Override
            public List<CandidateFacility> findCandidates(Double lat, Double lng, String vehicleType) {
                return List.of(
                        new CandidateFacility(UUID.randomUUID(), "No EV", "Addr", "Loc",
                                null, null, 10, 5, 0, 0, 0.0, 0, null),
                        new CandidateFacility(UUID.randomUUID(), "Has EV", "Addr", "Loc",
                                null, null, 10, 5, 2, 0, 0.0, 0, null)
                );
            }
        };

        RecommendationService service = new RecommendationService(repo);
        List<FacilityRecommendationDto> results = service.recommend(null, null, true, false, null, 5);
        assertEquals(1, results.size());
        assertEquals("Has EV", results.get(0).getName());

        assertThrows(IllegalArgumentException.class, () -> service.recommend(12.97, null, false, false, null, 5));
        assertThrows(IllegalArgumentException.class, () -> service.recommend(95.0, 77.0, false, false, null, 5));
    }
}
