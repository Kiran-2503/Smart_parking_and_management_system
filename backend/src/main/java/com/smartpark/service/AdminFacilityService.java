package com.smartpark.service;

import com.smartpark.dto.AdminFacilityDto;
import com.smartpark.model.Profile;
import com.smartpark.model.UserRole;
import com.smartpark.repository.AdminFacilityRepository;

import java.sql.SQLException;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.UUID;
import java.util.logging.Logger;

/**
 * Business service for administrator facility approval governance.
 */
public class AdminFacilityService {

    private static final Logger LOGGER = Logger.getLogger(AdminFacilityService.class.getName());

    private final AdminFacilityRepository repository;

    public AdminFacilityService() {
        this(new AdminFacilityRepository());
    }

    public AdminFacilityService(AdminFacilityRepository repository) {
        this.repository = repository;
    }

    public List<AdminFacilityDto> listAllFacilities(Profile actor) throws SQLException {
        requireAdmin(actor);
        return repository.findAllFacilities();
    }

    public AdminFacilityDto approve(Profile actor, UUID facilityId) throws SQLException {
        return transitionStatus(actor, facilityId, "APPROVED", null, false);
    }

    public AdminFacilityDto reject(Profile actor, UUID facilityId, String reason) throws SQLException {
        return transitionStatus(actor, facilityId, "REJECTED", reason, true);
    }

    public AdminFacilityDto requestChanges(Profile actor, UUID facilityId, String explanation) throws SQLException {
        return transitionStatus(actor, facilityId, "CHANGES_REQUESTED", explanation, true);
    }

    public AdminFacilityDto suspend(Profile actor, UUID facilityId, String reason) throws SQLException {
        return transitionStatus(actor, facilityId, "SUSPENDED", reason, true);
    }

    private AdminFacilityDto transitionStatus(
            Profile actor, UUID facilityId, String targetStatus, String reason, boolean reasonRequired)
            throws SQLException {
        requireAdmin(actor);
        if (facilityId == null) {
            throw new IllegalArgumentException("Facility ID is required.");
        }
        String trimmedReason = reason == null ? "" : reason.trim();
        if (reasonRequired && trimmedReason.isEmpty()) {
            throw new IllegalArgumentException("A reason or explanation is required for " + targetStatus + ".");
        }

        repository.findById(facilityId)
                .orElseThrow(() -> new NoSuchElementException("Facility not found."));

        AdminFacilityDto updated = repository.updateApprovalStatus(facilityId, targetStatus);
        LOGGER.info(String.format("Admin %s transitioned facility %s to %s",
                actor.getId(), facilityId, targetStatus));
        return updated;
    }

    private static void requireAdmin(Profile actor) {
        if (actor == null || actor.getRole() != UserRole.ADMIN) {
            throw new SecurityException("Administrator access required.");
        }
    }
}
