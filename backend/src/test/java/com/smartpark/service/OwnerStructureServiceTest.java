package com.smartpark.service;

import com.smartpark.dto.BuildingRequestDto;
import com.smartpark.dto.FloorRequestDto;
import com.smartpark.dto.SectionRequestDto;
import com.smartpark.dto.SlotRequestDto;
import com.smartpark.model.ParkingBuilding;
import com.smartpark.model.ParkingFloor;
import com.smartpark.model.ParkingSection;
import com.smartpark.model.ParkingSlot;
import com.smartpark.model.Profile;
import com.smartpark.model.UserRole;
import com.smartpark.repository.OwnerStructureRepository;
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
import static org.junit.jupiter.api.Assertions.assertThrows;

class OwnerStructureServiceTest {

    private static final UUID OWNER_A_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID OWNER_B_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");
    private static final UUID CUSTOMER_ID = UUID.fromString("33333333-3333-3333-3333-333333333333");
    private static final UUID ADMIN_ID = UUID.fromString("44444444-4444-4444-4444-444444444444");

    private static Profile ownerA() {
        return new Profile(OWNER_A_ID, UserRole.OWNER, "Owner A", null, null, OffsetDateTime.now(), OffsetDateTime.now());
    }

    private static Profile ownerB() {
        return new Profile(OWNER_B_ID, UserRole.OWNER, "Owner B", null, null, OffsetDateTime.now(), OffsetDateTime.now());
    }

    private static Profile customer() {
        return new Profile(CUSTOMER_ID, UserRole.CUSTOMER, "Customer", null, null, OffsetDateTime.now(), OffsetDateTime.now());
    }

    private static Profile admin() {
        return new Profile(ADMIN_ID, UserRole.ADMIN, "Admin", null, null, OffsetDateTime.now(), OffsetDateTime.now());
    }

    @Test
    void fullHierarchyCrudAnd3dPersistence() throws SQLException {
        InMemoryStructureRepo repo = new InMemoryStructureRepo();
        UUID facilityId = repo.registerFacility(OWNER_A_ID);
        OwnerStructureService service = new OwnerStructureService(repo);

        ParkingBuilding b = service.createBuilding(ownerA(), facilityId,
                new BuildingRequestDto("North Wing", "models/north.glb", "multi-storey", 1));
        assertEquals("North Wing", b.getName());

        ParkingFloor fl = service.createFloor(ownerA(), b.getId(),
                new FloorRequestDto(1, "Level 1", "layouts/l1.json", "{}"));
        assertEquals(1, fl.getFloorNumber());

        ParkingSection sec = service.createSection(ownerA(), fl.getId(),
                new SectionRequestDto("Zone A", "{}", 1));
        assertEquals("Zone A", sec.getName());

        ParkingSlot slot = service.createSlot(ownerA(), sec.getId(), new SlotRequestDto(
                "A-01", "EV", List.of("CAR", "EV"), "AVAILABLE",
                new BigDecimal("2.500"), new BigDecimal("0.000"), new BigDecimal("-4.000"),
                new BigDecimal("1.570"), new BigDecimal("2.60"), new BigDecimal("5.20")
        ));
        assertEquals("A-01", slot.getSlotNumber());
        assertEquals(new BigDecimal("2.500"), slot.getPosX());
        assertEquals(new BigDecimal("5.20"), slot.getLength());

        ParkingSlot patched = service.updateSlotStatus(ownerA(), slot.getId(), "OCCUPIED");
        assertEquals("OCCUPIED", patched.getStatus());
    }

    @Test
    void crossOwnerAndCustomerAccessDeniedAcrossHierarchy() throws SQLException {
        InMemoryStructureRepo repo = new InMemoryStructureRepo();
        UUID facilityId = repo.registerFacility(OWNER_A_ID);
        OwnerStructureService service = new OwnerStructureService(repo);

        ParkingBuilding b = service.createBuilding(ownerA(), facilityId,
                new BuildingRequestDto("North Wing", null, null, 1));
        ParkingFloor fl = service.createFloor(ownerA(), b.getId(),
                new FloorRequestDto(1, "Level 1", null, "{}"));
        ParkingSection sec = service.createSection(ownerA(), fl.getId(),
                new SectionRequestDto("Zone A", "{}", 1));
        ParkingSlot slot = service.createSlot(ownerA(), sec.getId(), validSlotReq());

        assertThrows(SecurityException.class, () -> service.listBuildings(ownerB(), facilityId));
        assertThrows(SecurityException.class, () -> service.createFloor(ownerB(), b.getId(), new FloorRequestDto(2, "L2", null, "{}")));
        assertThrows(SecurityException.class, () -> service.updateSection(ownerB(), sec.getId(), new SectionRequestDto("X", "{}", 0)));
        assertThrows(SecurityException.class, () -> service.deleteSlot(ownerB(), slot.getId()));
        assertThrows(SecurityException.class, () -> service.getSlot(customer(), slot.getId()));

        // Admin can access
        assertEquals("A-01", service.getSlot(admin(), slot.getId()).getSlotNumber());
    }

    @Test
    void missingParentThrowsNotFound() {
        InMemoryStructureRepo repo = new InMemoryStructureRepo();
        OwnerStructureService service = new OwnerStructureService(repo);
        UUID missingId = UUID.randomUUID();

        assertThrows(NoSuchElementException.class, () ->
                service.createBuilding(ownerA(), missingId, new BuildingRequestDto("B1", null, null, 1)));
        assertThrows(NoSuchElementException.class, () ->
                service.listFloors(ownerA(), missingId));
    }

    @Test
    void validatesSlotTypesStatusesVehiclesAndDimensions() throws SQLException {
        InMemoryStructureRepo repo = new InMemoryStructureRepo();
        UUID facilityId = repo.registerFacility(OWNER_A_ID);
        OwnerStructureService service = new OwnerStructureService(repo);
        ParkingBuilding b = service.createBuilding(ownerA(), facilityId, new BuildingRequestDto("B1", null, null, 1));
        ParkingFloor fl = service.createFloor(ownerA(), b.getId(), new FloorRequestDto(1, "F1", null, "{}"));
        ParkingSection sec = service.createSection(ownerA(), fl.getId(), new SectionRequestDto("S1", "{}", 0));

        // Invalid slot type
        assertThrows(IllegalArgumentException.class, () -> service.createSlot(ownerA(), sec.getId(),
                new SlotRequestDto("A-1", "INVALID", List.of("CAR"), "AVAILABLE",
                        BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                        new BigDecimal("2.5"), new BigDecimal("5.0"))));

        // Invalid status
        assertThrows(IllegalArgumentException.class, () -> service.createSlot(ownerA(), sec.getId(),
                new SlotRequestDto("A-1", "STANDARD", List.of("CAR"), "BROKEN",
                        BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                        new BigDecimal("2.5"), new BigDecimal("5.0"))));

        // Duplicate vehicle types
        assertThrows(IllegalArgumentException.class, () -> service.createSlot(ownerA(), sec.getId(),
                new SlotRequestDto("A-1", "STANDARD", List.of("CAR", "CAR"), "AVAILABLE",
                        BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                        new BigDecimal("2.5"), new BigDecimal("5.0"))));

        // Non-positive width
        assertThrows(IllegalArgumentException.class, () -> service.createSlot(ownerA(), sec.getId(),
                new SlotRequestDto("A-1", "STANDARD", List.of("CAR"), "AVAILABLE",
                        BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                        BigDecimal.ZERO, new BigDecimal("5.0"))));
    }

    @Test
    void safeDeletionBlocksWhenChildrenExist() throws SQLException {
        InMemoryStructureRepo repo = new InMemoryStructureRepo();
        UUID facilityId = repo.registerFacility(OWNER_A_ID);
        OwnerStructureService service = new OwnerStructureService(repo);

        ParkingBuilding b = service.createBuilding(ownerA(), facilityId, new BuildingRequestDto("B1", null, null, 1));
        ParkingFloor fl = service.createFloor(ownerA(), b.getId(), new FloorRequestDto(1, "F1", null, "{}"));
        ParkingSection sec = service.createSection(ownerA(), fl.getId(), new SectionRequestDto("S1", "{}", 0));
        ParkingSlot slot = service.createSlot(ownerA(), sec.getId(), validSlotReq());

        assertThrows(IllegalStateException.class, () -> service.deleteBuilding(ownerA(), b.getId()));
        assertThrows(IllegalStateException.class, () -> service.deleteFloor(ownerA(), fl.getId()));
        assertThrows(IllegalStateException.class, () -> service.deleteSection(ownerA(), sec.getId()));

        service.deleteSlot(ownerA(), slot.getId());
        service.deleteSection(ownerA(), sec.getId());
        service.deleteFloor(ownerA(), fl.getId());
        service.deleteBuilding(ownerA(), b.getId());
    }

    private static SlotRequestDto validSlotReq() {
        return new SlotRequestDto(
                "A-01", "STANDARD", List.of("CAR"), "AVAILABLE",
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                new BigDecimal("2.50"), new BigDecimal("5.00")
        );
    }

    private static final class InMemoryStructureRepo extends OwnerStructureRepository {
        private final Map<UUID, UUID> facilityOwners = new LinkedHashMap<>();
        private final Map<UUID, ParkingBuilding> buildings = new LinkedHashMap<>();
        private final Map<UUID, ParkingFloor> floors = new LinkedHashMap<>();
        private final Map<UUID, ParkingSection> sections = new LinkedHashMap<>();
        private final Map<UUID, ParkingSlot> slots = new LinkedHashMap<>();

        InMemoryStructureRepo() {
            super(null);
        }

        UUID registerFacility(UUID ownerId) {
            UUID id = UUID.randomUUID();
            facilityOwners.put(id, ownerId);
            return id;
        }

        @Override
        public Optional<UUID> findFacilityOwnerId(UUID facilityId) {
            return Optional.ofNullable(facilityOwners.get(facilityId));
        }

        @Override
        public Optional<UUID> findBuildingOwnerId(UUID buildingId) {
            ParkingBuilding b = buildings.get(buildingId);
            return b == null ? Optional.empty() : findFacilityOwnerId(b.getFacilityId());
        }

        @Override
        public Optional<UUID> findFloorOwnerId(UUID floorId) {
            ParkingFloor fl = floors.get(floorId);
            return fl == null ? Optional.empty() : findBuildingOwnerId(fl.getBuildingId());
        }

        @Override
        public Optional<UUID> findSectionOwnerId(UUID sectionId) {
            ParkingSection sec = sections.get(sectionId);
            return sec == null ? Optional.empty() : findFloorOwnerId(sec.getFloorId());
        }

        @Override
        public Optional<UUID> findSlotOwnerId(UUID slotId) {
            ParkingSlot sl = slots.get(slotId);
            return sl == null ? Optional.empty() : findSectionOwnerId(sl.getSectionId());
        }

        @Override
        public List<ParkingBuilding> listBuildingsByFacility(UUID facilityId) {
            List<ParkingBuilding> res = new ArrayList<>();
            buildings.values().stream().filter(b -> b.getFacilityId().equals(facilityId)).forEach(res::add);
            return res;
        }

        @Override
        public Optional<ParkingBuilding> findBuildingById(UUID buildingId) {
            return Optional.ofNullable(buildings.get(buildingId));
        }

        @Override
        public ParkingBuilding createBuilding(UUID facilityId, BuildingRequestDto req) {
            UUID id = UUID.randomUUID();
            ParkingBuilding b = new ParkingBuilding(id, facilityId, req.getName(), req.getAssetReference(),
                    req.getTemplateKey(), req.getAssetVersion(), OffsetDateTime.now(), OffsetDateTime.now());
            buildings.put(id, b);
            return b;
        }

        @Override
        public boolean hasDependentFloors(UUID buildingId) {
            return floors.values().stream().anyMatch(f -> f.getBuildingId().equals(buildingId));
        }

        @Override
        public boolean deleteBuilding(UUID buildingId) {
            return buildings.remove(buildingId) != null;
        }

        @Override
        public List<ParkingFloor> listFloorsByBuilding(UUID buildingId) {
            List<ParkingFloor> res = new ArrayList<>();
            floors.values().stream().filter(f -> f.getBuildingId().equals(buildingId)).forEach(res::add);
            return res;
        }

        @Override
        public ParkingFloor createFloor(UUID buildingId, FloorRequestDto req) {
            UUID id = UUID.randomUUID();
            ParkingFloor fl = new ParkingFloor(id, buildingId, req.getFloorNumber(), req.getName(),
                    req.getLayoutReference(), req.getLayoutMetadataJson(), OffsetDateTime.now(), OffsetDateTime.now());
            floors.put(id, fl);
            return fl;
        }

        @Override
        public boolean hasDependentSections(UUID floorId) {
            return sections.values().stream().anyMatch(s -> s.getFloorId().equals(floorId));
        }

        @Override
        public boolean deleteFloor(UUID floorId) {
            return floors.remove(floorId) != null;
        }

        @Override
        public List<ParkingSection> listSectionsByFloor(UUID floorId) {
            List<ParkingSection> res = new ArrayList<>();
            sections.values().stream().filter(s -> s.getFloorId().equals(floorId)).forEach(res::add);
            return res;
        }

        @Override
        public ParkingSection createSection(UUID floorId, SectionRequestDto req) {
            UUID id = UUID.randomUUID();
            ParkingSection sec = new ParkingSection(id, floorId, req.getName(), req.getLayoutInfoJson(),
                    req.getDisplayOrder(), OffsetDateTime.now(), OffsetDateTime.now());
            sections.put(id, sec);
            return sec;
        }

        @Override
        public ParkingSection updateSection(UUID sectionId, SectionRequestDto req) {
            ParkingSection old = sections.get(sectionId);
            ParkingSection updated = new ParkingSection(sectionId, old.getFloorId(), req.getName(),
                    req.getLayoutInfoJson(), req.getDisplayOrder(), old.getCreatedAt(), OffsetDateTime.now());
            sections.put(sectionId, updated);
            return updated;
        }

        @Override
        public boolean hasDependentSlots(UUID sectionId) {
            return slots.values().stream().anyMatch(s -> s.getSectionId().equals(sectionId));
        }

        @Override
        public boolean deleteSection(UUID sectionId) {
            return sections.remove(sectionId) != null;
        }

        @Override
        public Optional<ParkingSlot> findSlotById(UUID slotId) {
            return Optional.ofNullable(slots.get(slotId));
        }

        @Override
        public ParkingSlot createSlot(UUID sectionId, SlotRequestDto req) {
            UUID id = UUID.randomUUID();
            ParkingSlot slot = new ParkingSlot(id, sectionId, req.getSlotNumber(), req.getSlotType(),
                    req.getCompatibleVehicleTypes(), req.getStatus(), req.getPosX(), req.getPosY(),
                    req.getPosZ(), req.getRotationY(), req.getWidth(), req.getLength(),
                    null, OffsetDateTime.now(), OffsetDateTime.now());
            slots.put(id, slot);
            return slot;
        }

        @Override
        public ParkingSlot updateSlotStatus(UUID slotId, String status) {
            ParkingSlot old = slots.get(slotId);
            ParkingSlot updated = new ParkingSlot(slotId, old.getSectionId(), old.getSlotNumber(), old.getSlotType(),
                    old.getCompatibleVehicleTypes(), status, old.getPosX(), old.getPosY(), old.getPosZ(),
                    old.getRotationY(), old.getWidth(), old.getLength(), old.getPricingRuleId(),
                    old.getCreatedAt(), OffsetDateTime.now());
            slots.put(slotId, updated);
            return updated;
        }

        @Override
        public boolean deleteSlot(UUID slotId) {
            return slots.remove(slotId) != null;
        }
    }
}
