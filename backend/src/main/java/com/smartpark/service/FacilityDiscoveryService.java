package com.smartpark.service;

import com.smartpark.dto.FacilityDetailDto;
import com.smartpark.dto.FacilitySummaryDto;
import com.smartpark.repository.FacilityRepository;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Business service for public facility discovery, validation, and pagination.
 */
public class FacilityDiscoveryService {

    public static final int DEFAULT_PAGE = 1;
    public static final int DEFAULT_PAGE_SIZE = 20;
    public static final int MAX_PAGE_SIZE = 50;
    public static final double MAX_RADIUS_KM = 100.0;

    private final FacilityRepository facilityRepository;

    public FacilityDiscoveryService() {
        this(new FacilityRepository());
    }

    public FacilityDiscoveryService(FacilityRepository facilityRepository) {
        this.facilityRepository = facilityRepository;
    }

    public List<FacilitySummaryDto> searchFacilities(
            String query,
            Double lat,
            Double lng,
            Double radiusKm,
            boolean evOnly,
            boolean accessibleOnly,
            boolean availableOnly,
            int page,
            int pageSize
    ) throws SQLException {
        if ((lat != null && lng == null) || (lat == null && lng != null)) {
            throw new IllegalArgumentException("Both lat and lng must be provided together.");
        }
        if (lat != null && (lat < -90.0 || lat > 90.0)) {
            throw new IllegalArgumentException("Latitude must be between -90 and 90.");
        }
        if (lng != null && (lng < -180.0 || lng > 180.0)) {
            throw new IllegalArgumentException("Longitude must be between -180 and 180.");
        }
        if (radiusKm != null && (radiusKm <= 0.0 || radiusKm > MAX_RADIUS_KM)) {
            throw new IllegalArgumentException("Radius must be greater than 0 and at most 100 km.");
        }
        if (page < 1) {
            throw new IllegalArgumentException("Page must be at least 1.");
        }
        if (pageSize < 1 || pageSize > MAX_PAGE_SIZE) {
            throw new IllegalArgumentException("Page size must be between 1 and " + MAX_PAGE_SIZE + ".");
        }

        int offset = (page - 1) * pageSize;
        return facilityRepository.findApprovedFacilities(
                query, lat, lng, radiusKm, evOnly, accessibleOnly, availableOnly, pageSize, offset
        );
    }

    public Optional<FacilityDetailDto> getFacilityById(UUID facilityId) throws SQLException {
        if (facilityId == null) {
            throw new IllegalArgumentException("Facility ID is required.");
        }
        return facilityRepository.findApprovedFacilityById(facilityId);
    }
}
