package com.smartpark.repository;

import com.smartpark.dto.FacilityDetailDto;
import com.smartpark.dto.FacilitySummaryDto;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * JDBC repository for public discovery of APPROVED parking facilities.
 */
public class FacilityRepository {

    private final DatabaseConnectionProvider connectionProvider;

    public FacilityRepository() {
        this(new HikariConnectionProvider());
    }

    public FacilityRepository(DatabaseConnectionProvider connectionProvider) {
        this.connectionProvider = connectionProvider;
    }

    public List<FacilitySummaryDto> findApprovedFacilities(
            String query,
            Double lat,
            Double lng,
            Double radiusKm,
            boolean evOnly,
            boolean accessibleOnly,
            boolean availableOnly,
            int limit,
            int offset
    ) throws SQLException {
        boolean hasLocation = lat != null && lng != null;
        StringBuilder sql = new StringBuilder();
        sql.append("SELECT * FROM ( ");
        sql.append("  SELECT pf.id, pf.name, pf.address, pf.locality, pf.latitude, pf.longitude, pf.is_24_hours, ");
        sql.append("         COUNT(psl.id)::int AS total_slots, ");
        sql.append("         COUNT(psl.id) FILTER (WHERE psl.status = 'AVAILABLE')::int AS available_slots, ");
        sql.append("         COUNT(psl.id) FILTER (WHERE psl.slot_type = 'EV')::int AS ev_slots, ");
        sql.append("         COUNT(psl.id) FILTER (WHERE psl.slot_type = 'ACCESSIBLE')::int AS accessible_slots, ");
        if (hasLocation) {
            sql.append("         CASE WHEN pf.latitude IS NOT NULL AND pf.longitude IS NOT NULL THEN ");
            sql.append("           6371.0 * acos(LEAST(1.0, GREATEST(-1.0, ");
            sql.append("             cos(radians(?)) * cos(radians(pf.latitude)) * cos(radians(pf.longitude) - radians(?)) + ");
            sql.append("             sin(radians(?)) * sin(radians(pf.latitude)) ");
            sql.append("           ))) ");
            sql.append("         ELSE NULL END AS distance_km ");
        } else {
            sql.append("         NULL::double precision AS distance_km ");
        }
        sql.append("  FROM public.parking_facilities pf ");
        sql.append("  LEFT JOIN public.parking_buildings pb ON pb.facility_id = pf.id ");
        sql.append("  LEFT JOIN public.parking_floors pfl ON pfl.building_id = pb.id ");
        sql.append("  LEFT JOIN public.parking_sections psec ON psec.floor_id = pfl.id ");
        sql.append("  LEFT JOIN public.parking_slots psl ON psl.section_id = psec.id ");
        sql.append("  WHERE pf.approval_status = 'APPROVED' ");

        List<Object> params = new ArrayList<>();
        if (hasLocation) {
            params.add(lat);
            params.add(lng);
            params.add(lat);
        }

        if (query != null && !query.isBlank()) {
            sql.append("    AND (pf.name ILIKE ? OR pf.address ILIKE ? OR COALESCE(pf.locality, '') ILIKE ?) ");
            String pattern = "%" + query.trim() + "%";
            params.add(pattern);
            params.add(pattern);
            params.add(pattern);
        }

        sql.append("  GROUP BY pf.id ");

        List<String> havingClauses = new ArrayList<>();
        if (availableOnly) {
            havingClauses.add("COUNT(psl.id) FILTER (WHERE psl.status = 'AVAILABLE') > 0");
        }
        if (evOnly) {
            havingClauses.add("COUNT(psl.id) FILTER (WHERE psl.slot_type = 'EV') > 0");
        }
        if (accessibleOnly) {
            havingClauses.add("COUNT(psl.id) FILTER (WHERE psl.slot_type = 'ACCESSIBLE') > 0");
        }
        if (!havingClauses.isEmpty()) {
            sql.append("  HAVING ").append(String.join(" AND ", havingClauses)).append(" ");
        }

        sql.append(") sub ");
        if (hasLocation && radiusKm != null) {
            sql.append("WHERE sub.distance_km IS NOT NULL AND sub.distance_km <= ? ");
            params.add(radiusKm);
        }

        if (hasLocation) {
            sql.append("ORDER BY sub.distance_km ASC NULLS LAST, sub.name ASC ");
        } else {
            sql.append("ORDER BY sub.name ASC ");
        }
        sql.append("LIMIT ? OFFSET ?");
        params.add(limit);
        params.add(offset);

        List<FacilitySummaryDto> results = new ArrayList<>();
        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Double distance = rs.getObject("distance_km") != null
                            ? rs.getDouble("distance_km")
                            : null;
                    results.add(new FacilitySummaryDto(
                            rs.getObject("id", UUID.class),
                            rs.getString("name"),
                            rs.getString("address"),
                            rs.getString("locality"),
                            rs.getBigDecimal("latitude"),
                            rs.getBigDecimal("longitude"),
                            rs.getBoolean("is_24_hours"),
                            rs.getInt("total_slots"),
                            rs.getInt("available_slots"),
                            rs.getInt("ev_slots"),
                            rs.getInt("accessible_slots"),
                            distance
                    ));
                }
            }
        }
        return results;
    }

    public Optional<FacilityDetailDto> findApprovedFacilityById(UUID facilityId) throws SQLException {
        String facilitySql =
                "SELECT pf.id, pf.name, pf.description, pf.address, pf.locality, " +
                "       pf.latitude, pf.longitude, pf.operating_hours::text AS operating_hours, pf.is_24_hours, " +
                "       COUNT(psl.id)::int AS total_slots, " +
                "       COUNT(psl.id) FILTER (WHERE psl.status = 'AVAILABLE')::int AS available_slots, " +
                "       COUNT(psl.id) FILTER (WHERE psl.slot_type = 'EV')::int AS ev_slots, " +
                "       COUNT(psl.id) FILTER (WHERE psl.slot_type = 'ACCESSIBLE')::int AS accessible_slots " +
                "FROM public.parking_facilities pf " +
                "LEFT JOIN public.parking_buildings pb ON pb.facility_id = pf.id " +
                "LEFT JOIN public.parking_floors pfl ON pfl.building_id = pb.id " +
                "LEFT JOIN public.parking_sections psec ON psec.floor_id = pfl.id " +
                "LEFT JOIN public.parking_slots psl ON psl.section_id = psec.id " +
                "WHERE pf.id = ? AND pf.approval_status = 'APPROVED' " +
                "GROUP BY pf.id";

        String buildingsSql =
                "SELECT pb.id AS building_id, pb.name AS building_name, pb.asset_reference, pb.template_key, " +
                "       pfl.id AS floor_id, pfl.floor_number, pfl.name AS floor_name, pfl.layout_reference " +
                "FROM public.parking_buildings pb " +
                "LEFT JOIN public.parking_floors pfl ON pfl.building_id = pb.id " +
                "WHERE pb.facility_id = ? " +
                "ORDER BY pb.name ASC, pfl.floor_number ASC";

        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(facilitySql)) {
            ps.setObject(1, facilityId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }

                List<FacilityDetailDto.BuildingSummary> buildings = loadBuildings(conn, buildingsSql, facilityId);
                return Optional.of(new FacilityDetailDto(
                        rs.getObject("id", UUID.class),
                        rs.getString("name"),
                        rs.getString("description"),
                        rs.getString("address"),
                        rs.getString("locality"),
                        rs.getBigDecimal("latitude"),
                        rs.getBigDecimal("longitude"),
                        rs.getString("operating_hours"),
                        rs.getBoolean("is_24_hours"),
                        rs.getInt("total_slots"),
                        rs.getInt("available_slots"),
                        rs.getInt("ev_slots"),
                        rs.getInt("accessible_slots"),
                        buildings
                ));
            }
        }
    }

    private List<FacilityDetailDto.BuildingSummary> loadBuildings(
            Connection conn, String sql, UUID facilityId) throws SQLException {
        Map<UUID, BuildingAccumulator> map = new LinkedHashMap<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setObject(1, facilityId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    UUID bId = rs.getObject("building_id", UUID.class);
                    BuildingAccumulator acc = map.computeIfAbsent(bId, k -> {
                        try {
                            return new BuildingAccumulator(
                                    bId,
                                    rs.getString("building_name"),
                                    rs.getString("asset_reference"),
                                    rs.getString("template_key")
                            );
                        } catch (SQLException e) {
                            throw new RuntimeException(e);
                        }
                    });
                    UUID floorId = rs.getObject("floor_id", UUID.class);
                    if (floorId != null) {
                        acc.floors.add(new FacilityDetailDto.FloorSummary(
                                floorId,
                                rs.getInt("floor_number"),
                                rs.getString("floor_name"),
                                rs.getString("layout_reference")
                        ));
                    }
                }
            }
        }

        List<FacilityDetailDto.BuildingSummary> result = new ArrayList<>();
        for (BuildingAccumulator acc : map.values()) {
            result.add(new FacilityDetailDto.BuildingSummary(
                    acc.id, acc.name, acc.assetReference, acc.templateKey, acc.floors
            ));
        }
        return result;
    }

    private static final class BuildingAccumulator {
        final UUID id;
        final String name;
        final String assetReference;
        final String templateKey;
        final List<FacilityDetailDto.FloorSummary> floors = new ArrayList<>();

        BuildingAccumulator(UUID id, String name, String assetReference, String templateKey) {
            this.id = id;
            this.name = name;
            this.assetReference = assetReference;
            this.templateKey = templateKey;
        }
    }
}
