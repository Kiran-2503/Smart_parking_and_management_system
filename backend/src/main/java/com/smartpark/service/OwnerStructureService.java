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

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Set;
import java.util.UUID;

/**
 * Business service for owner-scoped management of buildings, floors, sections, and slots.
 */
public class OwnerStructureService {

    private static final Set<String> VALID_SLOT_TYPES = Set.of(
            "STANDARD", "COMPACT", "LARGE", "EV", "ACCESSIBLE", "TWO_WHEELER"
    );
    private static final Set<String> VALID_SLOT_STATUSES = Set.of(
            "AVAILABLE", "OCCUPIED", "RESERVED", "MAINTENANCE", "OUT_OF_SERVICE"
    );
    private static final Set<String> VALID_VEHICLE_TYPES = Set.of(
            "CAR", "TWO_WHEELER", "SUV", "EV", "VAN", "TRUCK"
    );
    private static final Set<String> VALID_CONNECTOR_TYPES = Set.of(
            "TYPE_2", "CCS2", "CHADEMO", "GB_T", "BHARAT_AC001", "BHARAT_DC001"
    );
    private static final Set<String> VALID_CHARGER_STATUSES = Set.of(
            "OPERATIONAL", "OFFLINE", "MAINTENANCE"
    );

    private final OwnerStructureRepository repo;

    public OwnerStructureService() {
        this(new OwnerStructureRepository());
    }

    public OwnerStructureService(OwnerStructureRepository repo) {
        this.repo = repo;
    }

    // ------------------------------------------------------------------------
    // Buildings
    // ------------------------------------------------------------------------

    public List<ParkingBuilding> listBuildings(Profile actor, UUID facilityId) throws SQLException {
        verifyFacilityOwnership(actor, facilityId);
        return repo.listBuildingsByFacility(facilityId);
    }

    public ParkingBuilding getBuilding(Profile actor, UUID buildingId) throws SQLException {
        verifyBuildingOwnership(actor, buildingId);
        return repo.findBuildingById(buildingId)
                .orElseThrow(() -> new NoSuchElementException("Building not found."));
    }

    public ParkingBuilding createBuilding(Profile actor, UUID facilityId, BuildingRequestDto req)
            throws SQLException {
        verifyFacilityOwnership(actor, facilityId);
        return repo.createBuilding(facilityId, validateBuilding(req));
    }

    public ParkingBuilding updateBuilding(Profile actor, UUID buildingId, BuildingRequestDto req)
            throws SQLException {
        verifyBuildingOwnership(actor, buildingId);
        return repo.updateBuilding(buildingId, validateBuilding(req));
    }

    public void deleteBuilding(Profile actor, UUID buildingId) throws SQLException {
        verifyBuildingOwnership(actor, buildingId);
        if (repo.hasDependentFloors(buildingId)) {
            throw new IllegalStateException("Cannot delete building with existing floors.");
        }
        repo.deleteBuilding(buildingId);
    }

    // ------------------------------------------------------------------------
    // Floors
    // ------------------------------------------------------------------------

    public List<ParkingFloor> listFloors(Profile actor, UUID buildingId) throws SQLException {
        verifyBuildingOwnership(actor, buildingId);
        return repo.listFloorsByBuilding(buildingId);
    }

    public ParkingFloor createFloor(Profile actor, UUID buildingId, FloorRequestDto req) throws SQLException {
        verifyBuildingOwnership(actor, buildingId);
        return repo.createFloor(buildingId, validateFloor(req));
    }

    public ParkingFloor updateFloor(Profile actor, UUID floorId, FloorRequestDto req) throws SQLException {
        verifyFloorOwnership(actor, floorId);
        return repo.updateFloor(floorId, validateFloor(req));
    }

    public void deleteFloor(Profile actor, UUID floorId) throws SQLException {
        verifyFloorOwnership(actor, floorId);
        if (repo.hasDependentSections(floorId)) {
            throw new IllegalStateException("Cannot delete floor with existing sections.");
        }
        repo.deleteFloor(floorId);
    }

    // ------------------------------------------------------------------------
    // Sections
    // ------------------------------------------------------------------------

    public List<ParkingSection> listSections(Profile actor, UUID floorId) throws SQLException {
        verifyFloorOwnership(actor, floorId);
        return repo.listSectionsByFloor(floorId);
    }

    public ParkingSection createSection(Profile actor, UUID floorId, SectionRequestDto req) throws SQLException {
        verifyFloorOwnership(actor, floorId);
        return repo.createSection(floorId, validateSection(req));
    }

    public ParkingSection updateSection(Profile actor, UUID sectionId, SectionRequestDto req) throws SQLException {
        verifySectionOwnership(actor, sectionId);
        return repo.updateSection(sectionId, validateSection(req));
    }

    public void deleteSection(Profile actor, UUID sectionId) throws SQLException {
        verifySectionOwnership(actor, sectionId);
        if (repo.hasDependentSlots(sectionId)) {
            throw new IllegalStateException("Cannot delete section with existing parking slots.");
        }
        repo.deleteSection(sectionId);
    }

    // ------------------------------------------------------------------------
    // Slots
    // ------------------------------------------------------------------------

    public List<ParkingSlot> listSlots(Profile actor, UUID sectionId) throws SQLException {
        verifySectionOwnership(actor, sectionId);
        return repo.listSlotsBySection(sectionId);
    }

    public ParkingSlot getSlot(Profile actor, UUID slotId) throws SQLException {
        verifySlotOwnership(actor, slotId);
        return repo.findSlotById(slotId)
                .orElseThrow(() -> new NoSuchElementException("Parking slot not found."));
    }

    public ParkingSlot createSlot(Profile actor, UUID sectionId, SlotRequestDto req) throws SQLException {
        verifySectionOwnership(actor, sectionId);
        return repo.createSlot(sectionId, validateSlot(req));
    }

    public ParkingSlot updateSlot(Profile actor, UUID slotId, SlotRequestDto req) throws SQLException {
        verifySlotOwnership(actor, slotId);
        return repo.updateSlot(slotId, validateSlot(req));
    }

    public ParkingSlot updateSlotStatus(Profile actor, UUID slotId, String status) throws SQLException {
        verifySlotOwnership(actor, slotId);
        String normalized = normalizeSlotStatus(status);
        return repo.updateSlotStatus(slotId, normalized);
    }

    public void deleteSlot(Profile actor, UUID slotId) throws SQLException {
        verifySlotOwnership(actor, slotId);
        repo.deleteSlot(slotId);
    }

    // ------------------------------------------------------------------------
    // Ownership & Role Verification
    // ------------------------------------------------------------------------

    private void verifyFacilityOwnership(Profile actor, UUID facilityId) throws SQLException {
        requireOwnerOrAdmin(actor);
        requireId(facilityId, "Facility ID");
        UUID ownerId = repo.findFacilityOwnerId(facilityId)
                .orElseThrow(() -> new NoSuchElementException("Facility not found."));
        assertOwnerMatches(actor, ownerId);
    }

    private void verifyBuildingOwnership(Profile actor, UUID buildingId) throws SQLException {
        requireOwnerOrAdmin(actor);
        requireId(buildingId, "Building ID");
        UUID ownerId = repo.findBuildingOwnerId(buildingId)
                .orElseThrow(() -> new NoSuchElementException("Building not found."));
        assertOwnerMatches(actor, ownerId);
    }

    private void verifyFloorOwnership(Profile actor, UUID floorId) throws SQLException {
        requireOwnerOrAdmin(actor);
        requireId(floorId, "Floor ID");
        UUID ownerId = repo.findFloorOwnerId(floorId)
                .orElseThrow(() -> new NoSuchElementException("Floor not found."));
        assertOwnerMatches(actor, ownerId);
    }

    private void verifySectionOwnership(Profile actor, UUID sectionId) throws SQLException {
        requireOwnerOrAdmin(actor);
        requireId(sectionId, "Section ID");
        UUID ownerId = repo.findSectionOwnerId(sectionId)
                .orElseThrow(() -> new NoSuchElementException("Section not found."));
        assertOwnerMatches(actor, ownerId);
    }

    private void verifySlotOwnership(Profile actor, UUID slotId) throws SQLException {
        requireOwnerOrAdmin(actor);
        requireId(slotId, "Slot ID");
        UUID ownerId = repo.findSlotOwnerId(slotId)
                .orElseThrow(() -> new NoSuchElementException("Parking slot not found."));
        assertOwnerMatches(actor, ownerId);
    }

    private static void requireOwnerOrAdmin(Profile actor) {
        if (actor == null || (actor.getRole() != UserRole.OWNER && actor.getRole() != UserRole.ADMIN)) {
            throw new SecurityException("Owner or administrator access required.");
        }
    }

    private static void assertOwnerMatches(Profile actor, UUID resourceOwnerId) {
        if (actor.getRole() == UserRole.ADMIN) {
            return;
        }
        if (!actor.getId().equals(resourceOwnerId)) {
            throw new SecurityException("You do not have permission to access this resource.");
        }
    }

    private static void requireId(UUID id, String label) {
        if (id == null) {
            throw new IllegalArgumentException(label + " is required.");
        }
    }

    // ------------------------------------------------------------------------
    // Input Validation
    // ------------------------------------------------------------------------

    private static BuildingRequestDto validateBuilding(BuildingRequestDto req) {
        if (req == null) throw new IllegalArgumentException("Building payload is required.");
        String name = req.getName() == null ? "" : req.getName().trim();
        if (name.isEmpty()) throw new IllegalArgumentException("Building name is required.");
        if (req.getAssetVersion() < 1) throw new IllegalArgumentException("assetVersion must be >= 1.");
        return new BuildingRequestDto(
                name,
                trimOrNull(req.getAssetReference()),
                trimOrNull(req.getTemplateKey()),
                req.getAssetVersion()
        );
    }

    private static FloorRequestDto validateFloor(FloorRequestDto req) {
        if (req == null) throw new IllegalArgumentException("Floor payload is required.");
        if (req.getFloorNumber() == null) throw new IllegalArgumentException("floorNumber is required.");
        String name = req.getName() == null ? "" : req.getName().trim();
        if (name.isEmpty()) throw new IllegalArgumentException("Floor name is required.");
        String meta = normalizeJsonObject(req.getLayoutMetadataJson(), "layoutMetadata");
        return new FloorRequestDto(req.getFloorNumber(), name, trimOrNull(req.getLayoutReference()), meta);
    }

    private static SectionRequestDto validateSection(SectionRequestDto req) {
        if (req == null) throw new IllegalArgumentException("Section payload is required.");
        String name = req.getName() == null ? "" : req.getName().trim();
        if (name.isEmpty()) throw new IllegalArgumentException("Section name is required.");
        String info = normalizeJsonObject(req.getLayoutInfoJson(), "layoutInfo");
        return new SectionRequestDto(name, info, req.getDisplayOrder());
    }

    private static SlotRequestDto validateSlot(SlotRequestDto req) {
        if (req == null) throw new IllegalArgumentException("Slot payload is required.");
        String slotNumber = req.getSlotNumber() == null ? "" : req.getSlotNumber().trim();
        if (slotNumber.isEmpty()) throw new IllegalArgumentException("slotNumber is required.");

        String slotType = req.getSlotType() == null ? "STANDARD" : req.getSlotType().trim().toUpperCase();
        if (!VALID_SLOT_TYPES.contains(slotType)) {
            throw new IllegalArgumentException("Unsupported slotType: " + slotType);
        }

        String status = normalizeSlotStatus(req.getStatus() == null ? "AVAILABLE" : req.getStatus());

        List<String> rawVehicles = req.getCompatibleVehicleTypes();
        if (rawVehicles == null || rawVehicles.isEmpty()) {
            throw new IllegalArgumentException("compatibleVehicleTypes must not be empty.");
        }
        Set<String> uniqueVehicles = new LinkedHashSet<>();
        for (String v : rawVehicles) {
            if (v == null || v.isBlank()) {
                throw new IllegalArgumentException("compatibleVehicleTypes must not contain blank values.");
            }
            String norm = v.trim().toUpperCase();
            if (!VALID_VEHICLE_TYPES.contains(norm)) {
                throw new IllegalArgumentException("Unsupported vehicle type: " + norm);
            }
            if (!uniqueVehicles.add(norm)) {
                throw new IllegalArgumentException("Duplicate vehicle type: " + norm);
            }
        }

        BigDecimal posX = req.getPosX() != null ? req.getPosX() : BigDecimal.ZERO;
        BigDecimal posY = req.getPosY() != null ? req.getPosY() : BigDecimal.ZERO;
        BigDecimal posZ = req.getPosZ() != null ? req.getPosZ() : BigDecimal.ZERO;
        BigDecimal rotationY = req.getRotationY() != null ? req.getRotationY() : BigDecimal.ZERO;
        BigDecimal width = req.getWidth() != null ? req.getWidth() : new BigDecimal("2.50");
        BigDecimal length = req.getLength() != null ? req.getLength() : new BigDecimal("5.00");

        if (width.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Slot width must be greater than 0.");
        }
        if (length.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Slot length must be greater than 0.");
        }

        SlotRequestDto normalized = new SlotRequestDto(
                slotNumber,
                slotType,
                List.copyOf(uniqueVehicles),
                status,
                posX,
                posY,
                posZ,
                rotationY,
                width,
                length
        );

        boolean hasEv = req.isHasEvCharger() || "EV".equals(slotType);
        normalized.setHasEvCharger(hasEv);
        if (hasEv) {
            String connector = req.getChargerConnectorType() == null ? "TYPE_2" : req.getChargerConnectorType().trim().toUpperCase();
            if (!VALID_CONNECTOR_TYPES.contains(connector)) {
                throw new IllegalArgumentException("Unsupported charger connector type: " + connector);
            }
            BigDecimal powerKw = req.getChargingPowerKw() != null ? req.getChargingPowerKw() : new BigDecimal("7.40");
            if (powerKw.compareTo(BigDecimal.ZERO) <= 0) {
                throw new IllegalArgumentException("Charging power (kW) must be greater than 0.");
            }
            if (req.getChargingRatePerKwh() != null && req.getChargingRatePerKwh().compareTo(BigDecimal.ZERO) < 0) {
                throw new IllegalArgumentException("Charging rate cannot be negative.");
            }
            String chargerStatus = req.getChargerStatus() == null ? "OPERATIONAL" : req.getChargerStatus().trim().toUpperCase();
            if (!VALID_CHARGER_STATUSES.contains(chargerStatus)) {
                throw new IllegalArgumentException("Unsupported charger status: " + chargerStatus);
            }
            normalized.setChargerConnectorType(connector);
            normalized.setChargingPowerKw(powerKw);
            normalized.setChargingRatePerKwh(req.getChargingRatePerKwh());
            normalized.setChargerStatus(chargerStatus);
        }

        normalized.setAccessible(req.isAccessible() || "ACCESSIBLE".equals(slotType));
        normalized.setAccessibilityNotes(trimOrNull(req.getAccessibilityNotes()));
        return normalized;
    }

    private static String normalizeSlotStatus(String status) {
        if (status == null || status.isBlank()) {
            throw new IllegalArgumentException("Slot status is required.");
        }
        String norm = status.trim().toUpperCase();
        if (!VALID_SLOT_STATUSES.contains(norm)) {
            throw new IllegalArgumentException("Unsupported slot status: " + norm);
        }
        return norm;
    }

    private static String normalizeJsonObject(String raw, String field) {
        if (raw == null || raw.isBlank()) {
            return "{}";
        }
        String trimmed = raw.trim();
        if (!trimmed.startsWith("{") || !trimmed.endsWith("}")) {
            throw new IllegalArgumentException(field + " must be a valid JSON object.");
        }
        return trimmed;
    }

    private static String trimOrNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
