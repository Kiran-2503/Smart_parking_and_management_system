package com.smartpark.service;

import com.smartpark.dto.AdminFacilityDto;
import com.smartpark.model.Profile;
import com.smartpark.model.UserRole;
import com.smartpark.repository.AdminFacilityRepository;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AdminFacilityServiceTest {

    private static final UUID ADMIN_ID = UUID.fromString("44444444-4444-4444-4444-444444444444");
    private static final UUID OWNER_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID CUSTOMER_ID = UUID.fromString("33333333-3333-3333-3333-333333333333");

    private static Profile admin() {
        return new Profile(ADMIN_ID, UserRole.ADMIN, "Admin", null, null, OffsetDateTime.now(), OffsetDateTime.now());
    }

    private static Profile owner() {
        return new Profile(OWNER_ID, UserRole.OWNER, "Owner", null, null, OffsetDateTime.now(), OffsetDateTime.now());
    }

    private static Profile customer() {
        return new Profile(CUSTOMER_ID, UserRole.CUSTOMER, "Customer", null, null, OffsetDateTime.now(), OffsetDateTime.now());
    }

    @Test
    void nonAdminCannotListOrTransitionFacilities() {
        InMemoryAdminRepo repo = new InMemoryAdminRepo();
        UUID facId = repo.seed("PENDING");
        AdminFacilityService service = new AdminFacilityService(repo);

        assertThrows(SecurityException.class, () -> service.listAllFacilities(owner()));
        assertThrows(SecurityException.class, () -> service.listAllFacilities(customer()));
        assertThrows(SecurityException.class, () -> service.approve(owner(), facId));
        assertThrows(SecurityException.class, () -> service.reject(customer(), facId, "Invalid"));
    }

    @Test
    void adminCanApproveRejectRequestChangesAndSuspend() throws SQLException {
        InMemoryAdminRepo repo = new InMemoryAdminRepo();
        UUID facId = repo.seed("PENDING");
        AdminFacilityService service = new AdminFacilityService(repo);

        assertEquals("APPROVED", service.approve(admin(), facId).getApprovalStatus());
        assertEquals("SUSPENDED", service.suspend(admin(), facId, "Safety audit").getApprovalStatus());
        assertEquals("CHANGES_REQUESTED", service.requestChanges(admin(), facId, "Fix address").getApprovalStatus());
        assertEquals("REJECTED", service.reject(admin(), facId, "Duplicate").getApprovalStatus());
    }

    @Test
    void rejectRequestChangesAndSuspendRequireReason() {
        InMemoryAdminRepo repo = new InMemoryAdminRepo();
        UUID facId = repo.seed("PENDING");
        AdminFacilityService service = new AdminFacilityService(repo);

        assertThrows(IllegalArgumentException.class, () -> service.reject(admin(), facId, "  "));
        assertThrows(IllegalArgumentException.class, () -> service.requestChanges(admin(), facId, null));
        assertThrows(IllegalArgumentException.class, () -> service.suspend(admin(), facId, ""));
    }

    @Test
    void missingFacilityThrowsNotFound() {
        AdminFacilityService service = new AdminFacilityService(new InMemoryAdminRepo());
        assertThrows(NoSuchElementException.class, () -> service.approve(admin(), UUID.randomUUID()));
    }

    private static final class InMemoryAdminRepo extends AdminFacilityRepository {
        private final Map<UUID, AdminFacilityDto> store = new LinkedHashMap<>();

        InMemoryAdminRepo() {
            super(null);
        }

        UUID seed(String status) {
            UUID id = UUID.randomUUID();
            store.put(id, new AdminFacilityDto(
                    id, OWNER_ID, "Owner Name", "9999999999",
                    "Central Hub", "Desc", "100 Main St", "Downtown",
                    status, true, OffsetDateTime.now(), OffsetDateTime.now()
            ));
            return id;
        }

        @Override
        public List<AdminFacilityDto> findAllFacilities() {
            return new ArrayList<>(store.values());
        }

        @Override
        public Optional<AdminFacilityDto> findById(UUID facilityId) {
            return Optional.ofNullable(store.get(facilityId));
        }

        @Override
        public AdminFacilityDto updateApprovalStatus(UUID facilityId, String newStatus) {
            AdminFacilityDto old = store.get(facilityId);
            AdminFacilityDto updated = new AdminFacilityDto(
                    old.getId(), old.getOwnerId(), old.getOwnerName(), old.getOwnerPhone(),
                    old.getName(), old.getDescription(), old.getAddress(), old.getLocality(),
                    newStatus, old.is24Hours(), old.getCreatedAt(), OffsetDateTime.now()
            );
            store.put(facilityId, updated);
            return updated;
        }
    }
}
