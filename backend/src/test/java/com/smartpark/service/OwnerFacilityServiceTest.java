package com.smartpark.service;

import com.smartpark.dto.OwnerDashboardDto;
import com.smartpark.dto.OwnerFacilityDto;
import com.smartpark.dto.OwnerFacilityRequestDto;
import com.smartpark.model.Profile;
import com.smartpark.model.UserRole;
import com.smartpark.repository.OwnerFacilityRepository;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OwnerFacilityServiceTest {

    private static final UUID OWNER_A_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID OWNER_B_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");
    private static final UUID CUSTOMER_ID = UUID.fromString("33333333-3333-3333-3333-333333333333");

    private static Profile ownerA() {
        return new Profile(OWNER_A_ID, UserRole.OWNER, "Owner A", null, null, OffsetDateTime.now(), OffsetDateTime.now());
    }

    private static Profile ownerB() {
        return new Profile(OWNER_B_ID, UserRole.OWNER, "Owner B", null, null, OffsetDateTime.now(), OffsetDateTime.now());
    }

    private static Profile customer() {
        return new Profile(CUSTOMER_ID, UserRole.CUSTOMER, "Customer", null, null, OffsetDateTime.now(), OffsetDateTime.now());
    }

    @Test
    void customerCannotAccessOwnerFacilityOperations() {
        OwnerFacilityService service = new OwnerFacilityService(new InMemoryFacilityRepo());
        OwnerFacilityRequestDto req = validRequest();

        assertThrows(SecurityException.class, () -> service.listFacilities(customer()));
        assertThrows(SecurityException.class, () -> service.getDashboard(customer()));
        assertThrows(SecurityException.class, () -> service.createFacility(customer(), req));
    }

    @Test
    void createFacilityForcesPendingAndOwnerId() throws SQLException {
        InMemoryFacilityRepo repo = new InMemoryFacilityRepo();
        OwnerFacilityService service = new OwnerFacilityService(repo);

        OwnerFacilityDto created = service.createFacility(ownerA(), validRequest());

        assertEquals(OWNER_A_ID, created.getOwnerId());
        assertEquals("PENDING", created.getApprovalStatus());
        assertEquals("Central Garage", created.getName());
    }

    @Test
    void crossOwnerAccessIsDenied() throws SQLException {
        InMemoryFacilityRepo repo = new InMemoryFacilityRepo();
        OwnerFacilityService service = new OwnerFacilityService(repo);
        OwnerFacilityDto created = service.createFacility(ownerA(), validRequest());

        assertThrows(SecurityException.class, () -> service.getFacility(ownerB(), created.getId()));
        assertThrows(SecurityException.class, () -> service.updateFacility(ownerB(), created.getId(), validRequest()));
        assertThrows(SecurityException.class, () -> service.resubmitFacility(ownerB(), created.getId()));
        assertThrows(SecurityException.class, () -> service.deleteFacility(ownerB(), created.getId()));
    }

    @Test
    void dashboardAggregatesCountsByStatus() throws SQLException {
        InMemoryFacilityRepo repo = new InMemoryFacilityRepo();
        OwnerFacilityService service = new OwnerFacilityService(repo);

        OwnerFacilityDto f1 = service.createFacility(ownerA(), validRequest());
        OwnerFacilityDto f2 = service.createFacility(ownerA(), validRequest());
        OwnerFacilityDto f3 = service.createFacility(ownerA(), validRequest());
        repo.setStatus(f1.getId(), "APPROVED");
        repo.setStatus(f2.getId(), "REJECTED");

        OwnerDashboardDto dashboard = service.getDashboard(ownerA());
        assertEquals(3, dashboard.getTotalFacilities());
        assertEquals(1, dashboard.getApprovedCount());
        assertEquals(1, dashboard.getPendingCount());
        assertEquals(1, dashboard.getRejectedCount());
    }

    @Test
    void resubmitAllowedOnlyForRejectedAndChangesRequested() throws SQLException {
        InMemoryFacilityRepo repo = new InMemoryFacilityRepo();
        OwnerFacilityService service = new OwnerFacilityService(repo);
        OwnerFacilityDto f = service.createFacility(ownerA(), validRequest());

        // PENDING -> cannot resubmit
        assertThrows(IllegalStateException.class, () -> service.resubmitFacility(ownerA(), f.getId()));

        // APPROVED -> cannot resubmit
        repo.setStatus(f.getId(), "APPROVED");
        assertThrows(IllegalStateException.class, () -> service.resubmitFacility(ownerA(), f.getId()));

        // REJECTED -> PENDING
        repo.setStatus(f.getId(), "REJECTED");
        OwnerFacilityDto resubmitted = service.resubmitFacility(ownerA(), f.getId());
        assertEquals("PENDING", resubmitted.getApprovalStatus());

        // CHANGES_REQUESTED -> PENDING
        repo.setStatus(f.getId(), "CHANGES_REQUESTED");
        OwnerFacilityDto resubmitted2 = service.resubmitFacility(ownerA(), f.getId());
        assertEquals("PENDING", resubmitted2.getApprovalStatus());
    }

    @Test
    void ownerEditingApprovedFacilityResetsStatusToPendingAtomically() throws SQLException {
        InMemoryFacilityRepo repo = new InMemoryFacilityRepo();
        OwnerFacilityService service = new OwnerFacilityService(repo);
        OwnerFacilityDto f = service.createFacility(ownerA(), validRequest());
        repo.setStatus(f.getId(), "APPROVED");

        OwnerFacilityRequestDto updatedReq = new OwnerFacilityRequestDto(
                "Central Garage Updated", "Updated description", "100 MG Road", "Bengaluru",
                new BigDecimal("12.971600"), new BigDecimal("77.594600"), "{}", false
        );
        OwnerFacilityDto updated = service.updateFacility(ownerA(), f.getId(), updatedReq);

        assertEquals("PENDING", updated.getApprovalStatus());
        assertEquals("Central Garage Updated", updated.getName());
    }

    @Test
    void invalidUpdateDoesNotAlterApprovedFacility() throws SQLException {
        InMemoryFacilityRepo repo = new InMemoryFacilityRepo();
        OwnerFacilityService service = new OwnerFacilityService(repo);
        OwnerFacilityDto f = service.createFacility(ownerA(), validRequest());
        repo.setStatus(f.getId(), "APPROVED");

        OwnerFacilityRequestDto badReq = new OwnerFacilityRequestDto(
                "X", null, "100 MG Road", null, null, null, "{}", false
        );
        assertThrows(IllegalArgumentException.class, () -> service.updateFacility(ownerA(), f.getId(), badReq));
        assertEquals("APPROVED", service.getFacility(ownerA(), f.getId()).getApprovalStatus());
    }

    @Test
    void suspendedFacilityCannotBeEditedByOwner() throws SQLException {
        InMemoryFacilityRepo repo = new InMemoryFacilityRepo();
        OwnerFacilityService service = new OwnerFacilityService(repo);
        OwnerFacilityDto f = service.createFacility(ownerA(), validRequest());
        repo.setStatus(f.getId(), "SUSPENDED");

        assertThrows(IllegalStateException.class, () -> service.updateFacility(ownerA(), f.getId(), validRequest()));
    }

    @Test
    void deleteBlockedWhenDependentBuildingsExist() throws SQLException {
        InMemoryFacilityRepo repo = new InMemoryFacilityRepo();
        OwnerFacilityService service = new OwnerFacilityService(repo);
        OwnerFacilityDto f = service.createFacility(ownerA(), validRequest());
        repo.setHasBuildings(f.getId(), true);

        assertThrows(IllegalStateException.class, () -> service.deleteFacility(ownerA(), f.getId()));

        repo.setHasBuildings(f.getId(), false);
        service.deleteFacility(ownerA(), f.getId());
        assertThrows(NoSuchElementException.class, () -> service.getFacility(ownerA(), f.getId()));
    }

    @Test
    void validatesFacilityInputs() {
        OwnerFacilityService service = new OwnerFacilityService(new InMemoryFacilityRepo());

        assertThrows(IllegalArgumentException.class, () -> service.createFacility(ownerA(),
                new OwnerFacilityRequestDto("A", null, "123 Main St", null, null, null, "{}", false)));
        assertThrows(IllegalArgumentException.class, () -> service.createFacility(ownerA(),
                new OwnerFacilityRequestDto("Valid Name", null, "12", null, null, null, "{}", false)));
        assertThrows(IllegalArgumentException.class, () -> service.createFacility(ownerA(),
                new OwnerFacilityRequestDto("Valid Name", null, "123 Main St", null, new BigDecimal("95"), new BigDecimal("77"), "{}", false)));
        assertThrows(IllegalArgumentException.class, () -> service.createFacility(ownerA(),
                new OwnerFacilityRequestDto("Valid Name", null, "123 Main St", null, new BigDecimal("12"), null, "{}", false)));
        assertFalse(false);
    }

    private static OwnerFacilityRequestDto validRequest() {
        return new OwnerFacilityRequestDto(
                "Central Garage",
                "Multi-level downtown parking",
                "100 MG Road",
                "Bengaluru",
                new BigDecimal("12.971600"),
                new BigDecimal("77.594600"),
                "{}",
                true
        );
    }

    private static final class InMemoryFacilityRepo extends OwnerFacilityRepository {
        private final Map<UUID, OwnerFacilityDto> store = new LinkedHashMap<>();
        private final Map<UUID, Boolean> buildingsFlag = new LinkedHashMap<>();

        InMemoryFacilityRepo() {
            super(null);
        }

        void setStatus(UUID id, String status) {
            OwnerFacilityDto old = store.get(id);
            store.put(id, new OwnerFacilityDto(
                    old.getId(), old.getOwnerId(), old.getName(), old.getDescription(),
                    old.getAddress(), old.getLocality(), old.getLatitude(), old.getLongitude(),
                    status, old.getOperatingHoursJson(), old.is24Hours(),
                    old.getBuildingCount(), old.getTotalSlots(), old.getAvailableSlots(),
                    old.getCreatedAt(), OffsetDateTime.now()
            ));
        }

        void setHasBuildings(UUID id, boolean has) {
            buildingsFlag.put(id, has);
        }

        @Override
        public List<OwnerFacilityDto> findAllByOwnerId(UUID ownerId) {
            List<OwnerFacilityDto> result = new ArrayList<>();
            for (OwnerFacilityDto dto : store.values()) {
                if (dto.getOwnerId().equals(ownerId)) {
                    result.add(dto);
                }
            }
            return result;
        }

        @Override
        public Optional<OwnerFacilityDto> findById(UUID facilityId) {
            return Optional.ofNullable(store.get(facilityId));
        }

        @Override
        public OwnerFacilityDto createFacility(UUID ownerId, OwnerFacilityRequestDto req) {
            UUID id = UUID.randomUUID();
            OwnerFacilityDto dto = new OwnerFacilityDto(
                    id, ownerId, req.getName(), req.getDescription(), req.getAddress(), req.getLocality(),
                    req.getLatitude(), req.getLongitude(), "PENDING", req.getOperatingHoursJson(),
                    req.is24Hours(), 0, 0, 0, OffsetDateTime.now(), OffsetDateTime.now()
            );
            store.put(id, dto);
            return dto;
        }

        @Override
        public OwnerFacilityDto updateFacility(UUID facilityId, OwnerFacilityRequestDto req, boolean resetToPending) {
            OwnerFacilityDto old = store.get(facilityId);
            String nextStatus = resetToPending ? "PENDING" : old.getApprovalStatus();
            OwnerFacilityDto updated = new OwnerFacilityDto(
                    old.getId(), old.getOwnerId(), req.getName(), req.getDescription(),
                    req.getAddress(), req.getLocality(), req.getLatitude(), req.getLongitude(),
                    nextStatus, req.getOperatingHoursJson(), req.is24Hours(),
                    old.getBuildingCount(), old.getTotalSlots(), old.getAvailableSlots(),
                    old.getCreatedAt(), OffsetDateTime.now()
            );
            store.put(facilityId, updated);
            return updated;
        }

        @Override
        public OwnerFacilityDto resubmitFacility(UUID facilityId) {
            setStatus(facilityId, "PENDING");
            return store.get(facilityId);
        }

        @Override
        public boolean hasDependentBuildings(UUID facilityId) {
            return Boolean.TRUE.equals(buildingsFlag.get(facilityId));
        }

        @Override
        public boolean deleteFacility(UUID facilityId) {
            return store.remove(facilityId) != null;
        }
    }
}
