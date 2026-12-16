package com.smartpark.repository;

import com.smartpark.dto.BuildingRequestDto;
import com.smartpark.dto.FloorRequestDto;
import com.smartpark.dto.SectionRequestDto;
import com.smartpark.dto.SlotRequestDto;
import com.smartpark.model.ParkingBuilding;
import com.smartpark.model.ParkingFloor;
import com.smartpark.model.ParkingSection;
import com.smartpark.model.ParkingSlot;

import java.sql.Array;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * JDBC repository for owner-scoped management of buildings, floors, sections, and slots.
 */
public class OwnerStructureRepository {

    private final DatabaseConnectionProvider connectionProvider;

    public OwnerStructureRepository() {
        this(new HikariConnectionProvider());
    }

    public OwnerStructureRepository(DatabaseConnectionProvider connectionProvider) {
        this.connectionProvider = connectionProvider;
    }

    // ------------------------------------------------------------------------
    // Hierarchy Ownership Lookups
    // ------------------------------------------------------------------------

    public Optional<UUID> findFacilityOwnerId(UUID facilityId) throws SQLException {
        return queryOwnerId("SELECT owner_id FROM public.parking_facilities WHERE id = ?", facilityId);
    }

    public Optional<UUID> findBuildingOwnerId(UUID buildingId) throws SQLException {
        return queryOwnerId(
                "SELECT pf.owner_id FROM public.parking_buildings pb " +
                "JOIN public.parking_facilities pf ON pf.id = pb.facility_id " +
                "WHERE pb.id = ?",
                buildingId
        );
    }

    public Optional<UUID> findFloorOwnerId(UUID floorId) throws SQLException {
        return queryOwnerId(
                "SELECT pf.owner_id FROM public.parking_floors pfl " +
                "JOIN public.parking_buildings pb ON pb.id = pfl.building_id " +
                "JOIN public.parking_facilities pf ON pf.id = pb.facility_id " +
                "WHERE pfl.id = ?",
                floorId
        );
    }

    public Optional<UUID> findSectionOwnerId(UUID sectionId) throws SQLException {
        return queryOwnerId(
                "SELECT pf.owner_id FROM public.parking_sections psec " +
                "JOIN public.parking_floors pfl ON pfl.id = psec.floor_id " +
                "JOIN public.parking_buildings pb ON pb.id = pfl.building_id " +
                "JOIN public.parking_facilities pf ON pf.id = pb.facility_id " +
                "WHERE psec.id = ?",
                sectionId
        );
    }

    public Optional<UUID> findSlotOwnerId(UUID slotId) throws SQLException {
        return queryOwnerId(
                "SELECT pf.owner_id FROM public.parking_slots psl " +
                "JOIN public.parking_sections psec ON psec.id = psl.section_id " +
                "JOIN public.parking_floors pfl ON pfl.id = psec.floor_id " +
                "JOIN public.parking_buildings pb ON pb.id = pfl.building_id " +
                "JOIN public.parking_facilities pf ON pf.id = pb.facility_id " +
                "WHERE psl.id = ?",
                slotId
        );
    }

    private Optional<UUID> queryOwnerId(String sql, UUID id) throws SQLException {
        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setObject(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                return Optional.of(rs.getObject("owner_id", UUID.class));
            }
        }
    }

    // ------------------------------------------------------------------------
    // Buildings
    // ------------------------------------------------------------------------

    public List<ParkingBuilding> listBuildingsByFacility(UUID facilityId) throws SQLException {
        String sql =
                "SELECT id, facility_id, name, asset_reference, template_key, asset_version, created_at, updated_at " +
                "FROM public.parking_buildings WHERE facility_id = ? ORDER BY name ASC";
        List<ParkingBuilding> list = new ArrayList<>();
        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setObject(1, facilityId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapBuilding(rs));
                }
            }
        }
        return list;
    }

    public Optional<ParkingBuilding> findBuildingById(UUID buildingId) throws SQLException {
        String sql =
                "SELECT id, facility_id, name, asset_reference, template_key, asset_version, created_at, updated_at " +
                "FROM public.parking_buildings WHERE id = ?";
        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setObject(1, buildingId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapBuilding(rs)) : Optional.empty();
            }
        }
    }

    public ParkingBuilding createBuilding(UUID facilityId, BuildingRequestDto req) throws SQLException {
        String sql =
                "INSERT INTO public.parking_buildings (facility_id, name, asset_reference, template_key, asset_version) " +
                "VALUES (?, ?, ?, ?, ?) " +
                "RETURNING id, facility_id, name, asset_reference, template_key, asset_version, created_at, updated_at";
        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setObject(1, facilityId);
            ps.setString(2, req.getName());
            setNullableString(ps, 3, req.getAssetReference());
            setNullableString(ps, 4, req.getTemplateKey());
            ps.setInt(5, req.getAssetVersion());
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return mapBuilding(rs);
            }
        }
    }

    public ParkingBuilding updateBuilding(UUID buildingId, BuildingRequestDto req) throws SQLException {
        String sql =
                "UPDATE public.parking_buildings " +
                "SET name = ?, asset_reference = ?, template_key = ?, asset_version = ? " +
                "WHERE id = ? " +
                "RETURNING id, facility_id, name, asset_reference, template_key, asset_version, created_at, updated_at";
        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, req.getName());
            setNullableString(ps, 2, req.getAssetReference());
            setNullableString(ps, 3, req.getTemplateKey());
            ps.setInt(4, req.getAssetVersion());
            ps.setObject(5, buildingId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new SQLException("Building not found for update.");
                }
                return mapBuilding(rs);
            }
        }
    }

    public boolean hasDependentFloors(UUID buildingId) throws SQLException {
        return queryExists("SELECT EXISTS (SELECT 1 FROM public.parking_floors WHERE building_id = ?)", buildingId);
    }

    public boolean deleteBuilding(UUID buildingId) throws SQLException {
        return executeDelete("DELETE FROM public.parking_buildings WHERE id = ?", buildingId);
    }

    // ------------------------------------------------------------------------
    // Floors
    // ------------------------------------------------------------------------

    public List<ParkingFloor> listFloorsByBuilding(UUID buildingId) throws SQLException {
        String sql =
                "SELECT id, building_id, floor_number, name, layout_reference, " +
                "       layout_metadata::text AS layout_metadata, created_at, updated_at " +
                "FROM public.parking_floors WHERE building_id = ? ORDER BY floor_number ASC";
        List<ParkingFloor> list = new ArrayList<>();
        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setObject(1, buildingId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapFloor(rs));
                }
            }
        }
        return list;
    }

    public ParkingFloor createFloor(UUID buildingId, FloorRequestDto req) throws SQLException {
        String sql =
                "INSERT INTO public.parking_floors (building_id, floor_number, name, layout_reference, layout_metadata) " +
                "VALUES (?, ?, ?, ?, ?::jsonb) " +
                "RETURNING id, building_id, floor_number, name, layout_reference, " +
                "          layout_metadata::text AS layout_metadata, created_at, updated_at";
        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setObject(1, buildingId);
            ps.setInt(2, req.getFloorNumber());
            ps.setString(3, req.getName());
            setNullableString(ps, 4, req.getLayoutReference());
            ps.setString(5, req.getLayoutMetadataJson());
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return mapFloor(rs);
            }
        }
    }

    public ParkingFloor updateFloor(UUID floorId, FloorRequestDto req) throws SQLException {
        String sql =
                "UPDATE public.parking_floors " +
                "SET floor_number = ?, name = ?, layout_reference = ?, layout_metadata = ?::jsonb " +
                "WHERE id = ? " +
                "RETURNING id, building_id, floor_number, name, layout_reference, " +
                "          layout_metadata::text AS layout_metadata, created_at, updated_at";
        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, req.getFloorNumber());
            ps.setString(2, req.getName());
            setNullableString(ps, 3, req.getLayoutReference());
            ps.setString(4, req.getLayoutMetadataJson());
            ps.setObject(5, floorId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new SQLException("Floor not found for update.");
                }
                return mapFloor(rs);
            }
        }
    }

    public boolean hasDependentSections(UUID floorId) throws SQLException {
        return queryExists("SELECT EXISTS (SELECT 1 FROM public.parking_sections WHERE floor_id = ?)", floorId);
    }

    public boolean deleteFloor(UUID floorId) throws SQLException {
        return executeDelete("DELETE FROM public.parking_floors WHERE id = ?", floorId);
    }

    // ------------------------------------------------------------------------
    // Sections
    // ------------------------------------------------------------------------

    public List<ParkingSection> listSectionsByFloor(UUID floorId) throws SQLException {
        String sql =
                "SELECT id, floor_id, name, layout_info::text AS layout_info, display_order, created_at, updated_at " +
                "FROM public.parking_sections WHERE floor_id = ? ORDER BY display_order ASC, name ASC";
        List<ParkingSection> list = new ArrayList<>();
        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setObject(1, floorId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapSection(rs));
                }
            }
        }
        return list;
    }

    public ParkingSection createSection(UUID floorId, SectionRequestDto req) throws SQLException {
        String sql =
                "INSERT INTO public.parking_sections (floor_id, name, layout_info, display_order) " +
                "VALUES (?, ?, ?::jsonb, ?) " +
                "RETURNING id, floor_id, name, layout_info::text AS layout_info, display_order, created_at, updated_at";
        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setObject(1, floorId);
            ps.setString(2, req.getName());
            ps.setString(3, req.getLayoutInfoJson());
            ps.setInt(4, req.getDisplayOrder());
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return mapSection(rs);
            }
        }
    }

    public ParkingSection updateSection(UUID sectionId, SectionRequestDto req) throws SQLException {
        String sql =
                "UPDATE public.parking_sections " +
                "SET name = ?, layout_info = ?::jsonb, display_order = ? " +
                "WHERE id = ? " +
                "RETURNING id, floor_id, name, layout_info::text AS layout_info, display_order, created_at, updated_at";
        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, req.getName());
            ps.setString(2, req.getLayoutInfoJson());
            ps.setInt(3, req.getDisplayOrder());
            ps.setObject(4, sectionId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new SQLException("Section not found for update.");
                }
                return mapSection(rs);
            }
        }
    }

    public boolean hasDependentSlots(UUID sectionId) throws SQLException {
        return queryExists("SELECT EXISTS (SELECT 1 FROM public.parking_slots WHERE section_id = ?)", sectionId);
    }

    public boolean deleteSection(UUID sectionId) throws SQLException {
        return executeDelete("DELETE FROM public.parking_sections WHERE id = ?", sectionId);
    }

    // ------------------------------------------------------------------------
    // Slots
    // ------------------------------------------------------------------------

    public List<ParkingSlot> listSlotsBySection(UUID sectionId) throws SQLException {
        String sql =
                "SELECT id, section_id, slot_number, slot_type::text AS slot_type, compatible_vehicle_types, " +
                "       status::text AS status, pos_x, pos_y, pos_z, rotation_y, width, length, " +
                "       pricing_rule_id, has_ev_charger, charger_connector_type, charging_power_kw, " +
                "       charging_rate_per_kwh, charger_status, is_accessible, accessibility_notes, " +
                "       created_at, updated_at " +
                "FROM public.parking_slots WHERE section_id = ? ORDER BY slot_number ASC";
        List<ParkingSlot> list = new ArrayList<>();
        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setObject(1, sectionId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapSlot(rs));
                }
            }
        }
        return list;
    }

    public Optional<ParkingSlot> findSlotById(UUID slotId) throws SQLException {
        String sql =
                "SELECT id, section_id, slot_number, slot_type::text AS slot_type, compatible_vehicle_types, " +
                "       status::text AS status, pos_x, pos_y, pos_z, rotation_y, width, length, " +
                "       pricing_rule_id, has_ev_charger, charger_connector_type, charging_power_kw, " +
                "       charging_rate_per_kwh, charger_status, is_accessible, accessibility_notes, " +
                "       created_at, updated_at " +
                "FROM public.parking_slots WHERE id = ?";
        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setObject(1, slotId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapSlot(rs)) : Optional.empty();
            }
        }
    }

    public ParkingSlot createSlot(UUID sectionId, SlotRequestDto req) throws SQLException {
        String sql =
                "INSERT INTO public.parking_slots " +
                "  (section_id, slot_number, slot_type, compatible_vehicle_types, status, " +
                "   pos_x, pos_y, pos_z, rotation_y, width, length, " +
                "   has_ev_charger, charger_connector_type, charging_power_kw, charging_rate_per_kwh, " +
                "   charger_status, is_accessible, accessibility_notes) " +
                "VALUES (?, ?, ?::public.slot_type, ?, ?::public.slot_status, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) " +
                "RETURNING id, section_id, slot_number, slot_type::text AS slot_type, compatible_vehicle_types, " +
                "          status::text AS status, pos_x, pos_y, pos_z, rotation_y, width, length, " +
                "          pricing_rule_id, has_ev_charger, charger_connector_type, charging_power_kw, " +
                "          charging_rate_per_kwh, charger_status, is_accessible, accessibility_notes, " +
                "          created_at, updated_at";
        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setObject(1, sectionId);
            ps.setString(2, req.getSlotNumber());
            ps.setString(3, req.getSlotType());
            Array vehicleArray = conn.createArrayOf("text", req.getCompatibleVehicleTypes().toArray(String[]::new));
            ps.setArray(4, vehicleArray);
            ps.setString(5, req.getStatus());
            ps.setBigDecimal(6, req.getPosX());
            ps.setBigDecimal(7, req.getPosY());
            ps.setBigDecimal(8, req.getPosZ());
            ps.setBigDecimal(9, req.getRotationY());
            ps.setBigDecimal(10, req.getWidth());
            ps.setBigDecimal(11, req.getLength());
            ps.setBoolean(12, req.isHasEvCharger());
            setNullableString(ps, 13, req.getChargerConnectorType());
            ps.setBigDecimal(14, req.getChargingPowerKw());
            ps.setBigDecimal(15, req.getChargingRatePerKwh());
            setNullableString(ps, 16, req.getChargerStatus());
            ps.setBoolean(17, req.isAccessible());
            setNullableString(ps, 18, req.getAccessibilityNotes());
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return mapSlot(rs);
            }
        }
    }

    public ParkingSlot updateSlot(UUID slotId, SlotRequestDto req) throws SQLException {
        String sql =
                "UPDATE public.parking_slots " +
                "SET slot_number = ?, slot_type = ?::public.slot_type, compatible_vehicle_types = ?, " +
                "    status = ?::public.slot_status, pos_x = ?, pos_y = ?, pos_z = ?, " +
                "    rotation_y = ?, width = ?, length = ?, " +
                "    has_ev_charger = ?, charger_connector_type = ?, charging_power_kw = ?, " +
                "    charging_rate_per_kwh = ?, charger_status = ?, is_accessible = ?, accessibility_notes = ? " +
                "WHERE id = ? " +
                "RETURNING id, section_id, slot_number, slot_type::text AS slot_type, compatible_vehicle_types, " +
                "          status::text AS status, pos_x, pos_y, pos_z, rotation_y, width, length, " +
                "          pricing_rule_id, has_ev_charger, charger_connector_type, charging_power_kw, " +
                "          charging_rate_per_kwh, charger_status, is_accessible, accessibility_notes, " +
                "          created_at, updated_at";
        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, req.getSlotNumber());
            ps.setString(2, req.getSlotType());
            Array vehicleArray = conn.createArrayOf("text", req.getCompatibleVehicleTypes().toArray(String[]::new));
            ps.setArray(3, vehicleArray);
            ps.setString(4, req.getStatus());
            ps.setBigDecimal(5, req.getPosX());
            ps.setBigDecimal(6, req.getPosY());
            ps.setBigDecimal(7, req.getPosZ());
            ps.setBigDecimal(8, req.getRotationY());
            ps.setBigDecimal(9, req.getWidth());
            ps.setBigDecimal(10, req.getLength());
            ps.setBoolean(11, req.isHasEvCharger());
            setNullableString(ps, 12, req.getChargerConnectorType());
            ps.setBigDecimal(13, req.getChargingPowerKw());
            ps.setBigDecimal(14, req.getChargingRatePerKwh());
            setNullableString(ps, 15, req.getChargerStatus());
            ps.setBoolean(16, req.isAccessible());
            setNullableString(ps, 17, req.getAccessibilityNotes());
            ps.setObject(18, slotId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new SQLException("Slot not found for update.");
                }
                return mapSlot(rs);
            }
        }
    }

    public ParkingSlot updateSlotStatus(UUID slotId, String status) throws SQLException {
        String sql =
                "UPDATE public.parking_slots " +
                "SET status = ?::public.slot_status " +
                "WHERE id = ? " +
                "RETURNING id, section_id, slot_number, slot_type::text AS slot_type, compatible_vehicle_types, " +
                "          status::text AS status, pos_x, pos_y, pos_z, rotation_y, width, length, " +
                "          pricing_rule_id, created_at, updated_at";
        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setObject(2, slotId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new SQLException("Slot not found for status update.");
                }
                return mapSlot(rs);
            }
        }
    }

    public boolean deleteSlot(UUID slotId) throws SQLException {
        return executeDelete("DELETE FROM public.parking_slots WHERE id = ?", slotId);
    }

    // ------------------------------------------------------------------------
    // Helpers & Mappers
    // ------------------------------------------------------------------------

    private boolean queryExists(String sql, UUID id) throws SQLException {
        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setObject(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getBoolean(1);
            }
        }
    }

    private boolean executeDelete(String sql, UUID id) throws SQLException {
        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setObject(1, id);
            return ps.executeUpdate() > 0;
        }
    }

    private static void setNullableString(PreparedStatement ps, int idx, String value) throws SQLException {
        if (value == null || value.isBlank()) {
            ps.setNull(idx, Types.VARCHAR);
        } else {
            ps.setString(idx, value);
        }
    }

    private static ParkingBuilding mapBuilding(ResultSet rs) throws SQLException {
        return new ParkingBuilding(
                rs.getObject("id", UUID.class),
                rs.getObject("facility_id", UUID.class),
                rs.getString("name"),
                rs.getString("asset_reference"),
                rs.getString("template_key"),
                rs.getInt("asset_version"),
                rs.getObject("created_at", OffsetDateTime.class),
                rs.getObject("updated_at", OffsetDateTime.class)
        );
    }

    private static ParkingFloor mapFloor(ResultSet rs) throws SQLException {
        return new ParkingFloor(
                rs.getObject("id", UUID.class),
                rs.getObject("building_id", UUID.class),
                rs.getInt("floor_number"),
                rs.getString("name"),
                rs.getString("layout_reference"),
                rs.getString("layout_metadata"),
                rs.getObject("created_at", OffsetDateTime.class),
                rs.getObject("updated_at", OffsetDateTime.class)
        );
    }

    private static ParkingSection mapSection(ResultSet rs) throws SQLException {
        return new ParkingSection(
                rs.getObject("id", UUID.class),
                rs.getObject("floor_id", UUID.class),
                rs.getString("name"),
                rs.getString("layout_info"),
                rs.getInt("display_order"),
                rs.getObject("created_at", OffsetDateTime.class),
                rs.getObject("updated_at", OffsetDateTime.class)
        );
    }

    private static ParkingSlot mapSlot(ResultSet rs) throws SQLException {
        Array sqlArr = rs.getArray("compatible_vehicle_types");
        List<String> vehicles = sqlArr != null && sqlArr.getArray() instanceof String[] arr
                ? Arrays.asList(arr)
                : List.of();
        ParkingSlot slot = new ParkingSlot(
                rs.getObject("id", UUID.class),
                rs.getObject("section_id", UUID.class),
                rs.getString("slot_number"),
                rs.getString("slot_type"),
                vehicles,
                rs.getString("status"),
                rs.getBigDecimal("pos_x"),
                rs.getBigDecimal("pos_y"),
                rs.getBigDecimal("pos_z"),
                rs.getBigDecimal("rotation_y"),
                rs.getBigDecimal("width"),
                rs.getBigDecimal("length"),
                rs.getObject("pricing_rule_id", UUID.class),
                rs.getObject("created_at", OffsetDateTime.class),
                rs.getObject("updated_at", OffsetDateTime.class)
        );
        slot.setHasEvCharger(rs.getBoolean("has_ev_charger"));
        slot.setChargerConnectorType(rs.getString("charger_connector_type"));
        slot.setChargingPowerKw(rs.getBigDecimal("charging_power_kw"));
        slot.setChargingRatePerKwh(rs.getBigDecimal("charging_rate_per_kwh"));
        slot.setChargerStatus(rs.getString("charger_status"));
        slot.setAccessible(rs.getBoolean("is_accessible"));
        slot.setAccessibilityNotes(rs.getString("accessibility_notes"));
        return slot;
    }
}
