package com.smartpark.repository;

import com.smartpark.dto.AdminFacilityDto;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * JDBC repository for administrator facility review and approval status updates.
 */
public class AdminFacilityRepository {

    private final DatabaseConnectionProvider connectionProvider;

    public AdminFacilityRepository() {
        this(new HikariConnectionProvider());
    }

    public AdminFacilityRepository(DatabaseConnectionProvider connectionProvider) {
        this.connectionProvider = connectionProvider;
    }

    public List<AdminFacilityDto> findAllFacilities() throws SQLException {
        String sql =
                "SELECT pf.id, pf.owner_id, p.full_name AS owner_name, p.phone AS owner_phone, " +
                "       pf.name, pf.description, pf.address, pf.locality, " +
                "       pf.approval_status::text AS approval_status, pf.is_24_hours, " +
                "       pf.created_at, pf.updated_at " +
                "FROM public.parking_facilities pf " +
                "JOIN public.profiles p ON p.id = pf.owner_id " +
                "ORDER BY pf.created_at DESC";

        List<AdminFacilityDto> list = new ArrayList<>();
        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        }
        return list;
    }

    public Optional<AdminFacilityDto> findById(UUID facilityId) throws SQLException {
        String sql =
                "SELECT pf.id, pf.owner_id, p.full_name AS owner_name, p.phone AS owner_phone, " +
                "       pf.name, pf.description, pf.address, pf.locality, " +
                "       pf.approval_status::text AS approval_status, pf.is_24_hours, " +
                "       pf.created_at, pf.updated_at " +
                "FROM public.parking_facilities pf " +
                "JOIN public.profiles p ON p.id = pf.owner_id " +
                "WHERE pf.id = ?";

        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setObject(1, facilityId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        }
    }

    public AdminFacilityDto updateApprovalStatus(UUID facilityId, String newStatus) throws SQLException {
        String sql =
                "UPDATE public.parking_facilities " +
                "SET approval_status = ?::public.facility_approval_status " +
                "WHERE id = ?";

        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, newStatus);
            ps.setObject(2, facilityId);
            int updated = ps.executeUpdate();
            if (updated == 0) {
                throw new SQLException("Facility not found for status update.");
            }
        }
        return findById(facilityId).orElseThrow(() -> new SQLException("Failed to reload facility."));
    }

    private static AdminFacilityDto mapRow(ResultSet rs) throws SQLException {
        return new AdminFacilityDto(
                rs.getObject("id", UUID.class),
                rs.getObject("owner_id", UUID.class),
                rs.getString("owner_name"),
                rs.getString("owner_phone"),
                rs.getString("name"),
                rs.getString("description"),
                rs.getString("address"),
                rs.getString("locality"),
                rs.getString("approval_status"),
                rs.getBoolean("is_24_hours"),
                rs.getObject("created_at", OffsetDateTime.class),
                rs.getObject("updated_at", OffsetDateTime.class)
        );
    }
}
