package com.smartpark.service;

import com.smartpark.dto.FacilityDetailDto;
import com.smartpark.dto.FacilitySummaryDto;
import com.smartpark.repository.FacilityRepository;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FacilityDiscoveryServiceTest {

    @Test
    void rejectsMismatchedLatLng() {
        FacilityDiscoveryService service = new FacilityDiscoveryService(new StubFacilityRepository());
        assertThrows(IllegalArgumentException.class, () ->
                service.searchFacilities(null, 12.97, null, null, false, false, false, 1, 20));
        assertThrows(IllegalArgumentException.class, () ->
                service.searchFacilities(null, null, 77.59, null, false, false, false, 1, 20));
    }

    @Test
    void rejectsOutOfRangeCoordinatesAndRadius() {
        FacilityDiscoveryService service = new FacilityDiscoveryService(new StubFacilityRepository());
        assertThrows(IllegalArgumentException.class, () ->
                service.searchFacilities(null, 95.0, 77.59, 5.0, false, false, false, 1, 20));
        assertThrows(IllegalArgumentException.class, () ->
                service.searchFacilities(null, 12.97, 190.0, 5.0, false, false, false, 1, 20));
        assertThrows(IllegalArgumentException.class, () ->
                service.searchFacilities(null, 12.97, 77.59, 0.0, false, false, false, 1, 20));
        assertThrows(IllegalArgumentException.class, () ->
                service.searchFacilities(null, 12.97, 77.59, 150.0, false, false, false, 1, 20));
    }

    @Test
    void rejectsInvalidPagination() {
        FacilityDiscoveryService service = new FacilityDiscoveryService(new StubFacilityRepository());
        assertThrows(IllegalArgumentException.class, () ->
                service.searchFacilities(null, null, null, null, false, false, false, 0, 20));
        assertThrows(IllegalArgumentException.class, () ->
                service.searchFacilities(null, null, null, null, false, false, false, 1, 0));
        assertThrows(IllegalArgumentException.class, () ->
                service.searchFacilities(null, null, null, null, false, false, false, 1, 51));
    }

    @Test
    void computesOffsetAndDelegatesFilters() throws SQLException {
        StubFacilityRepository repo = new StubFacilityRepository();
        FacilityDiscoveryService service = new FacilityDiscoveryService(repo);

        List<FacilitySummaryDto> results = service.searchFacilities(
                "Central", 12.97, 77.59, 10.0, true, false, true, 3, 15
        );

        assertEquals(1, results.size());
        assertEquals(15, repo.lastLimit);
        assertEquals(30, repo.lastOffset);
        assertTrue(repo.lastEvOnly);
        assertTrue(repo.lastAvailableOnly);
    }

    @Test
    void rejectsNullFacilityId() {
        FacilityDiscoveryService service = new FacilityDiscoveryService(new StubFacilityRepository());
        assertThrows(IllegalArgumentException.class, () -> service.getFacilityById(null));
    }

    private static final class StubFacilityRepository extends FacilityRepository {
        int lastLimit;
        int lastOffset;
        boolean lastEvOnly;
        boolean lastAvailableOnly;

        StubFacilityRepository() {
            super(null);
        }

        @Override
        public List<FacilitySummaryDto> findApprovedFacilities(
                String query, Double lat, Double lng, Double radiusKm,
                boolean evOnly, boolean accessibleOnly, boolean availableOnly,
                int limit, int offset) {
            this.lastLimit = limit;
            this.lastOffset = offset;
            this.lastEvOnly = evOnly;
            this.lastAvailableOnly = availableOnly;
            return List.of(new FacilitySummaryDto(
                    UUID.randomUUID(), "Central Hub", "100 Main St", "Downtown",
                    new BigDecimal("12.971600"), new BigDecimal("77.594600"),
                    true, 50, 12, 4, 2, 1.25
            ));
        }

        @Override
        public Optional<FacilityDetailDto> findApprovedFacilityById(UUID facilityId) {
            return Optional.empty();
        }
    }
}
