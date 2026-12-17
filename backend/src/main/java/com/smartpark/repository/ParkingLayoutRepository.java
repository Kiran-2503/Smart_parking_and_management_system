package com.smartpark.repository;

import com.smartpark.dto.FloorLayoutDto;
import com.smartpark.dto.SlotDto;

import java.sql.Array;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * JDBC repository for retrieving floor, section, and slot 3D layout data
 * for APPROVED parking facilities.
 */
public class ParkingLayoutRepository {

    private final DatabaseConnectionProvider connectionProvider;

    public ParkingLayoutRepository() {
        this(new HikariConnectionProvider());
    }

    public ParkingLayoutRepository(DatabaseConnectionProvider connectionProvider) {
        this.connectionProvider = connectionProvider;
    }

    public Optional<FloorLayoutDto> findApprovedFloorLayout(UUID floorId) throws SQLException {
        String floorSql =
                "SELECT pf.id AS facility_id, pf.name AS facility_name, " +
                "       pb.id AS building_id, pb.name AS building_name, " +
                "       pfl.id AS floor_id, pfl.floor_number, pfl.name AS floor_name, " +
                "       pfl.layout_reference, pfl.layout_metadata::text AS layout_metadata " +
                "FROM public.parking_floors pfl " +
                "JOIN public.parking_buildings pb ON pb.id = pfl.building_id " +
                "JOIN public.parking_facilities pf ON pf.id = pb.facility_id " +
                "WHERE pfl.id = ? AND pf.approval_status = 'APPROVED'";

        String sectionsAndSlotsSql =
                "SELECT psec.id AS section_id, psec.name AS section_name, " +
                "       psec.layout_info::text AS layout_info, psec.display_order, " +
                "       psl.id AS slot_id, psl.slot_number, psl.slot_type::text AS slot_type, " +
                "       psl.compatible_vehicle_types, psl.status::text AS status, " +
                "       psl.pos_x, psl.pos_y, psl.pos_z, psl.rotation_y, psl.width, psl.length, " +
                "       psl.has_ev_charger, psl.charger_connector_type, psl.charging_power_kw, " +
                "       psl.charging_rate_per_kwh, psl.charger_status, psl.is_accessible, psl.accessibility_notes, " +
                "       COALESCE(" +
                "           (SELECT v.vehicle_type::text FROM public.parking_sessions ps " +
                "            JOIN public.vehicles v ON v.id = ps.vehicle_id " +
                "            WHERE ps.slot_id = psl.id AND ps.status = 'ACTIVE' " +
                "            ORDER BY ps.entry_time DESC LIMIT 1), " +
                "           (SELECT v.vehicle_type::text FROM public.reservations r " +
                "            JOIN public.vehicles v ON v.id = r.vehicle_id " +
                "            WHERE r.slot_id = psl.id AND r.status IN ('CHECKED_IN', 'CONFIRMED') " +
                "            ORDER BY r.start_time ASC LIMIT 1)" +
                "       ) AS active_vehicle_type " +
                "FROM public.parking_sections psec " +
                "LEFT JOIN public.parking_slots psl ON psl.section_id = psec.id " +
                "WHERE psec.floor_id = ? " +
                "ORDER BY psec.display_order ASC, psec.name ASC, psl.slot_number ASC";

        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(floorSql)) {
            ps.setObject(1, floorId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }

                List<FloorLayoutDto.SectionLayout> sections = loadSections(conn, sectionsAndSlotsSql, floorId);
                return Optional.of(new FloorLayoutDto(
                        rs.getObject("facility_id", UUID.class),
                        rs.getString("facility_name"),
                        rs.getObject("building_id", UUID.class),
                        rs.getString("building_name"),
                        rs.getObject("floor_id", UUID.class),
                        rs.getInt("floor_number"),
                        rs.getString("floor_name"),
                        rs.getString("layout_reference"),
                        rs.getString("layout_metadata"),
                        sections
                ));
            }
        }
    }

    private List<FloorLayoutDto.SectionLayout> loadSections(
            Connection conn, String sql, UUID floorId) throws SQLException {
        Map<UUID, SectionAccumulator> map = new LinkedHashMap<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setObject(1, floorId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    UUID sectionId = rs.getObject("section_id", UUID.class);
                    SectionAccumulator acc = map.computeIfAbsent(sectionId, k -> {
                        try {
                            return new SectionAccumulator(
                                    sectionId,
                                    rs.getString("section_name"),
                                    rs.getString("layout_info"),
                                    rs.getInt("display_order")
                            );
                        } catch (SQLException e) {
                            throw new RuntimeException(e);
                        }
                    });

                    UUID slotId = rs.getObject("slot_id", UUID.class);
                    if (slotId != null) {
                        SlotDto slotDto = new SlotDto(
                                slotId,
                                sectionId,
                                rs.getString("slot_number"),
                                rs.getString("slot_type"),
                                extractTextArray(rs.getArray("compatible_vehicle_types")),
                                rs.getString("status"),
                                rs.getBigDecimal("pos_x"),
                                rs.getBigDecimal("pos_y"),
                                rs.getBigDecimal("pos_z"),
                                rs.getBigDecimal("rotation_y"),
                                rs.getBigDecimal("width"),
                                rs.getBigDecimal("length")
                        );
                        slotDto.setHasEvCharger(rs.getBoolean("has_ev_charger"));
                        slotDto.setChargerConnectorType(rs.getString("charger_connector_type"));
                        slotDto.setChargingPowerKw(rs.getBigDecimal("charging_power_kw"));
                        slotDto.setChargingRatePerKwh(rs.getBigDecimal("charging_rate_per_kwh"));
                        slotDto.setChargerStatus(rs.getString("charger_status"));
                        slotDto.setAccessible(rs.getBoolean("is_accessible"));
                        slotDto.setAccessibilityNotes(rs.getString("accessibility_notes"));
                        slotDto.setActiveVehicleType(rs.getString("active_vehicle_type"));
                        acc.slots.add(slotDto);
                    }
                }
            }
        }

        List<FloorLayoutDto.SectionLayout> result = new ArrayList<>();
        for (SectionAccumulator acc : map.values()) {
            result.add(new FloorLayoutDto.SectionLayout(
                    acc.id, acc.name, acc.layoutInfoJson, acc.displayOrder, acc.slots
            ));
        }
        return result;
    }

    private static List<String> extractTextArray(Array sqlArray) throws SQLException {
        if (sqlArray == null) {
            return List.of();
        }
        Object raw = sqlArray.getArray();
        if (raw instanceof String[] strings) {
            return Arrays.asList(strings);
        }
        return List.of();
    }

    private static final class SectionAccumulator {
        final UUID id;
        final String name;
        final String layoutInfoJson;
        final int displayOrder;
        final List<SlotDto> slots = new ArrayList<>();

        SectionAccumulator(UUID id, String name, String layoutInfoJson, int displayOrder) {
            this.id = id;
            this.name = name;
            this.layoutInfoJson = layoutInfoJson;
            this.displayOrder = displayOrder;
        }
    }
}
