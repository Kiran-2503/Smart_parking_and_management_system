package com.smartpark.repository;

import com.smartpark.dto.NavigationEdgeDto;
import com.smartpark.dto.NavigationNodeDto;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * JDBC repository for indoor navigation nodes and edges.
 */
public class NavigationRepository {

    public static final class SlotTarget {
        public final UUID slotId;
        public final UUID buildingId;
        public final UUID floorId;
        public final String approvalStatus;

        public SlotTarget(UUID slotId, UUID buildingId, UUID floorId, String approvalStatus) {
            this.slotId = slotId;
            this.buildingId = buildingId;
            this.floorId = floorId;
            this.approvalStatus = approvalStatus;
        }
    }

    private final DatabaseConnectionProvider connectionProvider;

    public NavigationRepository() {
        this(new HikariConnectionProvider());
    }

    public NavigationRepository(DatabaseConnectionProvider connectionProvider) {
        this.connectionProvider = connectionProvider;
    }

    public Optional<SlotTarget> findSlotTarget(UUID slotId) throws SQLException {
        String sql =
                "SELECT psl.id AS slot_id, pb.id AS building_id, pfl.id AS floor_id, " +
                "       pf.approval_status::text AS approval_status " +
                "FROM public.parking_slots psl " +
                "JOIN public.parking_sections psec ON psec.id = psl.section_id " +
                "JOIN public.parking_floors pfl ON pfl.id = psec.floor_id " +
                "JOIN public.parking_buildings pb ON pb.id = pfl.building_id " +
                "JOIN public.parking_facilities pf ON pf.id = pb.facility_id " +
                "WHERE psl.id = ?";
        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setObject(1, slotId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return Optional.empty();
                return Optional.of(new SlotTarget(
                        rs.getObject("slot_id", UUID.class),
                        rs.getObject("building_id", UUID.class),
                        rs.getObject("floor_id", UUID.class),
                        rs.getString("approval_status")
                ));
            }
        }
    }

    public List<NavigationNodeDto> listNodesByBuilding(UUID buildingId) throws SQLException {
        String sql =
                "SELECT nn.id, nn.building_id, nn.floor_id, pfl.floor_number, pfl.name AS floor_name, " +
                "       nn.node_type, nn.label, nn.pos_x, nn.pos_y, nn.pos_z, nn.is_accessible, nn.slot_id " +
                "FROM public.navigation_nodes nn " +
                "JOIN public.parking_floors pfl ON pfl.id = nn.floor_id " +
                "WHERE nn.building_id = ? " +
                "ORDER BY pfl.floor_number ASC, nn.label ASC";
        List<NavigationNodeDto> list = new ArrayList<>();
        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setObject(1, buildingId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapNode(rs));
            }
        }
        return list;
    }

    public List<NavigationEdgeDto> listEdgesByBuilding(UUID buildingId) throws SQLException {
        String sql =
                "SELECT id, building_id, from_node_id, to_node_id, weight, is_accessible, instruction, bidirectional " +
                "FROM public.navigation_edges WHERE building_id = ?";
        List<NavigationEdgeDto> list = new ArrayList<>();
        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setObject(1, buildingId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapEdge(rs));
            }
        }
        return list;
    }

    public NavigationNodeDto createNode(UUID buildingId, UUID floorId, String nodeType, String label,
                                        BigDecimal posX, BigDecimal posY, BigDecimal posZ,
                                        boolean isAccessible, UUID slotId) throws SQLException {
        String sql =
                "INSERT INTO public.navigation_nodes " +
                "  (building_id, floor_id, node_type, label, pos_x, pos_y, pos_z, is_accessible, slot_id) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?) RETURNING id";
        UUID newId;
        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setObject(1, buildingId);
            ps.setObject(2, floorId);
            ps.setString(3, nodeType);
            ps.setString(4, label);
            ps.setBigDecimal(5, posX);
            ps.setBigDecimal(6, posY);
            ps.setBigDecimal(7, posZ);
            ps.setBoolean(8, isAccessible);
            if (slotId == null) ps.setNull(9, Types.OTHER);
            else ps.setObject(9, slotId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                newId = rs.getObject("id", UUID.class);
            }
        }
        return listNodesByBuilding(buildingId).stream()
                .filter(n -> n.getId().equals(newId))
                .findFirst()
                .orElseThrow(() -> new SQLException("Failed to reload navigation node."));
    }

    public NavigationEdgeDto createEdge(UUID buildingId, UUID fromNodeId, UUID toNodeId,
                                        BigDecimal weight, boolean isAccessible,
                                        String instruction, boolean bidirectional) throws SQLException {
        String sql =
                "INSERT INTO public.navigation_edges " +
                "  (building_id, from_node_id, to_node_id, weight, is_accessible, instruction, bidirectional) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?) " +
                "RETURNING id, building_id, from_node_id, to_node_id, weight, is_accessible, instruction, bidirectional";
        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setObject(1, buildingId);
            ps.setObject(2, fromNodeId);
            ps.setObject(3, toNodeId);
            ps.setBigDecimal(4, weight);
            ps.setBoolean(5, isAccessible);
            if (instruction == null || instruction.isBlank()) ps.setNull(6, Types.VARCHAR);
            else ps.setString(6, instruction.trim());
            ps.setBoolean(7, bidirectional);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return mapEdge(rs);
            }
        }
    }

    public Optional<UUID> findNodeBuildingId(UUID nodeId) throws SQLException {
        return queryBuildingId("SELECT building_id FROM public.navigation_nodes WHERE id = ?", nodeId);
    }

    public Optional<UUID> findEdgeBuildingId(UUID edgeId) throws SQLException {
        return queryBuildingId("SELECT building_id FROM public.navigation_edges WHERE id = ?", edgeId);
    }

    public boolean deleteNode(UUID nodeId) throws SQLException {
        return executeDelete("DELETE FROM public.navigation_nodes WHERE id = ?", nodeId);
    }

    public boolean deleteEdge(UUID edgeId) throws SQLException {
        return executeDelete("DELETE FROM public.navigation_edges WHERE id = ?", edgeId);
    }

    private Optional<UUID> queryBuildingId(String sql, UUID id) throws SQLException {
        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setObject(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(rs.getObject("building_id", UUID.class)) : Optional.empty();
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

    private static NavigationNodeDto mapNode(ResultSet rs) throws SQLException {
        return new NavigationNodeDto(
                rs.getObject("id", UUID.class),
                rs.getObject("building_id", UUID.class),
                rs.getObject("floor_id", UUID.class),
                rs.getInt("floor_number"),
                rs.getString("floor_name"),
                rs.getString("node_type"),
                rs.getString("label"),
                rs.getBigDecimal("pos_x"),
                rs.getBigDecimal("pos_y"),
                rs.getBigDecimal("pos_z"),
                rs.getBoolean("is_accessible"),
                rs.getObject("slot_id", UUID.class)
        );
    }

    private static NavigationEdgeDto mapEdge(ResultSet rs) throws SQLException {
        return new NavigationEdgeDto(
                rs.getObject("id", UUID.class),
                rs.getObject("building_id", UUID.class),
                rs.getObject("from_node_id", UUID.class),
                rs.getObject("to_node_id", UUID.class),
                rs.getBigDecimal("weight"),
                rs.getBoolean("is_accessible"),
                rs.getString("instruction"),
                rs.getBoolean("bidirectional")
        );
    }
}
