package com.smartpark.service;

import com.smartpark.dto.OwnerDashboardDto;
import com.smartpark.dto.OwnerFacilityDto;
import com.smartpark.dto.OwnerFacilityRequestDto;
import com.smartpark.model.Profile;
import com.smartpark.model.UserRole;
import com.smartpark.repository.OwnerFacilityRepository;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.UUID;

/**
 * Business service for owner-scoped facility management and approval governance.
 */
public class OwnerFacilityService {

    private static final BigDecimal MIN_LAT = new BigDecimal("-90");
    private static final BigDecimal MAX_LAT = new BigDecimal("90");
    private static final BigDecimal MIN_LNG = new BigDecimal("-180");
    private static final BigDecimal MAX_LNG = new BigDecimal("180");

    private final OwnerFacilityRepository facilityRepository;

    public OwnerFacilityService() {
        this(new OwnerFacilityRepository());
    }

    public OwnerFacilityService(OwnerFacilityRepository facilityRepository) {
        this.facilityRepository = facilityRepository;
    }

    public OwnerDashboardDto getDashboard(Profile actor) throws SQLException {
        List<OwnerFacilityDto> facilities = listFacilities(actor);
        int approved = 0;
        int pending = 0;
        int rejected = 0;
        int changesRequested = 0;
        int suspended = 0;

        for (OwnerFacilityDto f : facilities) {
            switch (f.getApprovalStatus()) {
                case "APPROVED" -> approved++;
                case "PENDING" -> pending++;
                case "REJECTED" -> rejected++;
                case "CHANGES_REQUESTED" -> changesRequested++;
                case "SUSPENDED" -> suspended++;
                default -> { }
            }
        }

        return new OwnerDashboardDto(
                facilities.size(),
                approved,
                pending,
                rejected,
                changesRequested,
                suspended,
                facilities
        );
    }

    public List<OwnerFacilityDto> listFacilities(Profile actor) throws SQLException {
        requireOwnerOrAdmin(actor);
        return facilityRepository.findAllByOwnerId(actor.getId());
    }

    public OwnerFacilityDto getFacility(Profile actor, UUID facilityId) throws SQLException {
        requireOwnerOrAdmin(actor);
        if (facilityId == null) {
            throw new IllegalArgumentException("Facility ID is required.");
        }
        OwnerFacilityDto facility = facilityRepository.findById(facilityId)
                .orElseThrow(() -> new NoSuchElementException("Facility not found."));
        requireOwnership(actor, facility);
        return facility;
    }

    public OwnerFacilityDto createFacility(Profile actor, OwnerFacilityRequestDto req) throws SQLException {
        requireOwnerOrAdmin(actor);
        OwnerFacilityRequestDto normalized = validateAndNormalize(req);
        return facilityRepository.createFacility(actor.getId(), normalized);
    }

    public OwnerFacilityDto updateFacility(Profile actor, UUID facilityId, OwnerFacilityRequestDto req)
            throws SQLException {
        OwnerFacilityDto existing = getFacility(actor, facilityId);
        if ("SUSPENDED".equals(existing.getApprovalStatus()) && actor.getRole() != UserRole.ADMIN) {
            throw new IllegalStateException("Suspended facilities cannot be modified.");
        }
        OwnerFacilityRequestDto normalized = validateAndNormalize(req);
        boolean resetToPending = actor.getRole() != UserRole.ADMIN
                && "APPROVED".equals(existing.getApprovalStatus());
        return facilityRepository.updateFacility(facilityId, normalized, resetToPending);
    }

    public OwnerFacilityDto resubmitFacility(Profile actor, UUID facilityId) throws SQLException {
        OwnerFacilityDto existing = getFacility(actor, facilityId);
        String status = existing.getApprovalStatus();
        if (!"REJECTED".equals(status) && !"CHANGES_REQUESTED".equals(status)) {
            throw new IllegalStateException(
                    "Only REJECTED or CHANGES_REQUESTED facilities can be resubmitted for approval.");
        }
        return facilityRepository.resubmitFacility(facilityId);
    }

    public void deleteFacility(Profile actor, UUID facilityId) throws SQLException {
        getFacility(actor, facilityId);
        if (facilityRepository.hasDependentBuildings(facilityId)) {
            throw new IllegalStateException(
                    "Cannot delete facility with existing buildings. Remove dependent buildings first.");
        }
        facilityRepository.deleteFacility(facilityId);
    }

    private static void requireOwnerOrAdmin(Profile actor) {
        if (actor == null || (actor.getRole() != UserRole.OWNER && actor.getRole() != UserRole.ADMIN)) {
            throw new SecurityException("Owner or administrator access required.");
        }
    }

    private static void requireOwnership(Profile actor, OwnerFacilityDto facility) {
        if (actor.getRole() == UserRole.ADMIN) {
            return;
        }
        if (!facility.getOwnerId().equals(actor.getId())) {
            throw new SecurityException("You do not have permission to access this facility.");
        }
    }

    private static OwnerFacilityRequestDto validateAndNormalize(OwnerFacilityRequestDto req) {
        if (req == null) {
            throw new IllegalArgumentException("Facility payload is required.");
        }
        String name = req.getName() == null ? "" : req.getName().trim();
        if (name.length() < 2) {
            throw new IllegalArgumentException("Facility name must be at least 2 characters.");
        }

        String address = req.getAddress() == null ? "" : req.getAddress().trim();
        if (address.length() < 3) {
            throw new IllegalArgumentException("Facility address must be at least 3 characters.");
        }

        BigDecimal lat = req.getLatitude();
        BigDecimal lng = req.getLongitude();
        if ((lat != null && lng == null) || (lat == null && lng != null)) {
            throw new IllegalArgumentException("Both latitude and longitude must be provided together.");
        }
        if (lat != null && (lat.compareTo(MIN_LAT) < 0 || lat.compareTo(MAX_LAT) > 0)) {
            throw new IllegalArgumentException("Latitude must be between -90 and 90.");
        }
        if (lng != null && (lng.compareTo(MIN_LNG) < 0 || lng.compareTo(MAX_LNG) > 0)) {
            throw new IllegalArgumentException("Longitude must be between -180 and 180.");
        }

        String hours = req.getOperatingHoursJson();
        if (hours == null || hours.isBlank()) {
            hours = "{}";
        } else {
            hours = hours.trim();
            if (!hours.startsWith("{") || !hours.endsWith("}")) {
                throw new IllegalArgumentException("operatingHours must be a valid JSON object.");
            }
        }

        return new OwnerFacilityRequestDto(
                name,
                req.getDescription() != null ? req.getDescription().trim() : null,
                address,
                req.getLocality() != null ? req.getLocality().trim() : null,
                lat,
                lng,
                hours,
                req.is24Hours()
        );
    }
}
