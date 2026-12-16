package com.smartpark.repository;

import com.smartpark.dto.OwnerFacilityDto;
import com.smartpark.dto.OwnerFacilityRequestDto;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * JDBC repository for owner-scoped parking facility management.
 */
public class OwnerFacilityRepository {

    private final DatabaseConnectionProvider connectionProvider;

    public OwnerFacilityRepository() {
        this(new HikariConnectionProvider());
    }

    public OwnerFacilityRepository(DatabaseConnectionProvider connectionProvider) {
        this.connectionProvider = connectionProvider;
    }

    public List<OwnerFacilityDto> findAllByOwnerId(UUID ownerId) throws SQLException {
        String sql =
                "SELECT pf.id, pf.owner_id, pf.name, pf.description, pf.address, pf.locality, " +
                "       pf.latitude, pf.longitude, pf.approval_status::text AS approval_status, " +
                "       pf.operating_hours::text AS operating_hours, pf.is_24_hours, " +
                "       pf.created_at, pf.updated_at, " +
                "       COUNT(DISTINCT pb.id)::int AS building_count, " +
                "       COUNT(psl.id)::int AS total_slots, " +
                "       COUNT(psl.id) FILTER (WHERE psl.status = 'AVAILABLE')::int AS available_slots " +
                "FROM public.parking_facilities pf " +
                "LEFT JOIN public.parking_buildings pb ON pb.facility_id = pf.id " +
                "LEFT JOIN public.parking_floors pfl ON pfl.building_id = pb.id " +
                "LEFT JOIN public.parking_sections psec ON psec.floor_id = pfl.id " +
                "LEFT JOIN public.parking_slots psl ON psl.section_id = psec.id " +
                "WHERE pf.owner_id = ? " +
                "GROUP BY pf.id " +
                "ORDER BY pf.updated_at DESC, pf.created_at DESC";

        List<OwnerFacilityDto> list = new ArrayList<>();
        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setObject(1, ownerId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    public Optional<OwnerFacilityDto> findById(UUID facilityId) throws SQLException {
        String sql =
                "SELECT pf.id, pf.owner_id, pf.name, pf.description, pf.address, pf.locality, " +
                "       pf.latitude, pf.longitude, pf.approval_status::text AS approval_status, " +
                "       pf.operating_hours::text AS operating_hours, pf.is_24_hours, " +
                "       pf.created_at, pf.updated_at, " +
                "       COUNT(DISTINCT pb.id)::int AS building_count, " +
                "       COUNT(psl.id)::int AS total_slots, " +
                "       COUNT(psl.id) FILTER (WHERE psl.status = 'AVAILABLE')::int AS available_slots " +
                "FROM public.parking_facilities pf " +
                "LEFT JOIN public.parking_buildings pb ON pb.facility_id = pf.id " +
                "LEFT JOIN public.parking_floors pfl ON pfl.building_id = pb.id " +
                "LEFT JOIN public.parking_sections psec ON psec.floor_id = pfl.id " +
                "LEFT JOIN public.parking_slots psl ON psl.section_id = psec.id " +
                "WHERE pf.id = ? " +
                "GROUP BY pf.id";

        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setObject(1, facilityId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                return Optional.of(mapRow(rs));
            }
        }
    }

    public OwnerFacilityDto createFacility(UUID ownerId, OwnerFacilityRequestDto req) throws SQLException {
        String sql =
                "INSERT INTO public.parking_facilities " +
                "  (owner_id, name, description, address, locality, latitude, longitude, " +
                "   approval_status, operating_hours, is_24_hours) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, 'PENDING'::public.facility_approval_status, ?::jsonb, ?) " +
                "RETURNING id";

        UUID newId;
        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setObject(1, ownerId);
            ps.setString(2, req.getName());
            setNullableString(ps, 3, req.getDescription());
            ps.setString(4, req.getAddress());
            setNullableString(ps, 5, req.getLocality());
            setNullableDecimal(ps, 6, req.getLatitude());
            setNullableDecimal(ps, 7, req.getLongitude());
            ps.setString(8, req.getOperatingHoursJson());
            ps.setBoolean(9, req.is24Hours());

            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                newId = rs.getObject("id", UUID.class);
            }
        }
        return findById(newId).orElseThrow(() -> new SQLException("Failed to reload created facility."));
    }

    public OwnerFacilityDto updateFacility(UUID facilityId, OwnerFacilityRequestDto req, boolean resetToPending)
            throws SQLException {
        String sql = resetToPending
                ? "UPDATE public.parking_facilities " +
                  "SET name = ?, description = ?, address = ?, locality = ?, " +
                  "    latitude = ?, longitude = ?, operating_hours = ?::jsonb, is_24_hours = ?, " +
                  "    approval_status = 'PENDING'::public.facility_approval_status " +
                  "WHERE id = ?"
                : "UPDATE public.parking_facilities " +
                  "SET name = ?, description = ?, address = ?, locality = ?, " +
                  "    latitude = ?, longitude = ?, operating_hours = ?::jsonb, is_24_hours = ? " +
                  "WHERE id = ?";

        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, req.getName());
            setNullableString(ps, 2, req.getDescription());
            ps.setString(3, req.getAddress());
            setNullableString(ps, 4, req.getLocality());
            setNullableDecimal(ps, 5, req.getLatitude());
            setNullableDecimal(ps, 6, req.getLongitude());
            ps.setString(7, req.getOperatingHoursJson());
            ps.setBoolean(8, req.is24Hours());
            ps.setObject(9, facilityId);
            ps.executeUpdate();
        }
        return findById(facilityId).orElseThrow(() -> new SQLException("Failed to reload updated facility."));
    }

    public OwnerFacilityDto resubmitFacility(UUID facilityId) throws SQLException {
        String sql =
                "UPDATE public.parking_facilities " +
                "SET approval_status = 'PENDING'::public.facility_approval_status " +
                "WHERE id = ? AND approval_status IN ('REJECTED', 'CHANGES_REQUESTED')";

        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setObject(1, facilityId);
            int updated = ps.executeUpdate();
            if (updated == 0) {
                throw new IllegalStateException("Facility is not eligible for resubmission.");
            }
        }
        return findById(facilityId).orElseThrow(() -> new SQLException("Failed to reload resubmitted facility."));
    }

    public boolean hasDependentBuildings(UUID facilityId) throws SQLException {
        String sql = "SELECT EXISTS (SELECT 1 FROM public.parking_buildings WHERE facility_id = ?)";
        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setObject(1, facilityId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getBoolean(1);
            }
        }
    }

    public boolean deleteFacility(UUID facilityId) throws SQLException {
        String sql = "DELETE FROM public.parking_facilities WHERE id = ?";
        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setObject(1, facilityId);
            return ps.executeUpdate() > 0;
        }
    }

    private static OwnerFacilityDto mapRow(ResultSet rs) throws SQLException {
        return new OwnerFacilityDto(
                rs.getObject("id", UUID.class),
                rs.getObject("owner_id", UUID.class),
                rs.getString("name"),
                rs.getString("description"),
                rs.getString("address"),
                rs.getString("locality"),
                rs.getBigDecimal("latitude"),
                rs.getBigDecimal("longitude"),
                rs.getString("approval_status"),
                rs.getString("operating_hours"),
                rs.getBoolean("is_24_hours"),
                rs.getInt("building_count"),
                rs.getInt("total_slots"),
                rs.getInt("available_slots"),
                rs.getObject("created_at", OffsetDateTime.class),
                rs.getObject("updated_at", OffsetDateTime.class)
        );
    }

    private static void setNullableString(PreparedStatement ps, int index, String value) throws SQLException {
        if (value == null || value.isBlank()) {
            ps.setNull(index, Types.VARCHAR);
        } else {
            ps.setString(index, value);
        }
    }

    private static void setNullableDecimal(PreparedStatement ps, int index, java.math.BigDecimal value)
            throws SQLException {
        if (value == null) {
            ps.setNull(index, Types.NUMERIC);
        } else {
            ps.setBigDecimal(index, value);
        }
    }
}
