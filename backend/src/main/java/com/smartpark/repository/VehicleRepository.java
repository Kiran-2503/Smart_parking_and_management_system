package com.smartpark.repository;

import com.smartpark.dto.VehicleRequestDto;
import com.smartpark.model.Vehicle;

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
 * JDBC repository for customer-scoped vehicle management.
 */
public class VehicleRepository {

    private final DatabaseConnectionProvider connectionProvider;

    public VehicleRepository() {
        this(new HikariConnectionProvider());
    }

    public VehicleRepository(DatabaseConnectionProvider connectionProvider) {
        this.connectionProvider = connectionProvider;
    }

    public List<Vehicle> findAllByCustomerId(UUID customerId) throws SQLException {
        String sql =
                "SELECT id, customer_id, registration_number, vehicle_type, make, model, color, " +
                "       is_ev, is_default, created_at, updated_at " +
                "FROM public.vehicles WHERE customer_id = ? " +
                "ORDER BY is_default DESC, created_at DESC";
        List<Vehicle> list = new ArrayList<>();
        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setObject(1, customerId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    public Optional<Vehicle> findById(UUID vehicleId) throws SQLException {
        String sql =
                "SELECT id, customer_id, registration_number, vehicle_type, make, model, color, " +
                "       is_ev, is_default, created_at, updated_at " +
                "FROM public.vehicles WHERE id = ?";
        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setObject(1, vehicleId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        }
    }

    public Vehicle createVehicle(UUID customerId, VehicleRequestDto req) throws SQLException {
        String clearDefaultSql = "UPDATE public.vehicles SET is_default = false WHERE customer_id = ? AND is_default = true";
        String insertSql =
                "INSERT INTO public.vehicles " +
                "  (customer_id, registration_number, vehicle_type, make, model, color, is_ev, is_default) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?) " +
                "RETURNING id, customer_id, registration_number, vehicle_type, make, model, color, " +
                "          is_ev, is_default, created_at, updated_at";

        try (Connection conn = connectionProvider.getConnection()) {
            conn.setAutoCommit(false);
            try {
                if (req.isDefault()) {
                    try (PreparedStatement clearPs = conn.prepareStatement(clearDefaultSql)) {
                        clearPs.setObject(1, customerId);
                        clearPs.executeUpdate();
                    }
                }
                try (PreparedStatement ps = conn.prepareStatement(insertSql)) {
                    ps.setObject(1, customerId);
                    ps.setString(2, req.getRegistrationNumber());
                    ps.setString(3, req.getVehicleType());
                    setNullableString(ps, 4, req.getMake());
                    setNullableString(ps, 5, req.getModel());
                    setNullableString(ps, 6, req.getColor());
                    ps.setBoolean(7, req.isEv());
                    ps.setBoolean(8, req.isDefault());
                    try (ResultSet rs = ps.executeQuery()) {
                        rs.next();
                        Vehicle created = mapRow(rs);
                        conn.commit();
                        return created;
                    }
                }
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    public Vehicle updateVehicle(UUID vehicleId, UUID customerId, VehicleRequestDto req) throws SQLException {
        String clearDefaultSql = "UPDATE public.vehicles SET is_default = false WHERE customer_id = ? AND is_default = true AND id <> ?";
        String updateSql =
                "UPDATE public.vehicles " +
                "SET registration_number = ?, vehicle_type = ?, make = ?, model = ?, color = ?, is_ev = ?, is_default = ? " +
                "WHERE id = ? " +
                "RETURNING id, customer_id, registration_number, vehicle_type, make, model, color, " +
                "          is_ev, is_default, created_at, updated_at";

        try (Connection conn = connectionProvider.getConnection()) {
            conn.setAutoCommit(false);
            try {
                if (req.isDefault()) {
                    try (PreparedStatement clearPs = conn.prepareStatement(clearDefaultSql)) {
                        clearPs.setObject(1, customerId);
                        clearPs.setObject(2, vehicleId);
                        clearPs.executeUpdate();
                    }
                }
                try (PreparedStatement ps = conn.prepareStatement(updateSql)) {
                    ps.setString(1, req.getRegistrationNumber());
                    ps.setString(2, req.getVehicleType());
                    setNullableString(ps, 3, req.getMake());
                    setNullableString(ps, 4, req.getModel());
                    setNullableString(ps, 5, req.getColor());
                    ps.setBoolean(6, req.isEv());
                    ps.setBoolean(7, req.isDefault());
                    ps.setObject(8, vehicleId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new SQLException("Vehicle not found for update.");
                        }
                        Vehicle updated = mapRow(rs);
                        conn.commit();
                        return updated;
                    }
                }
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    public Vehicle setDefaultVehicle(UUID vehicleId, UUID customerId) throws SQLException {
        String clearSql = "UPDATE public.vehicles SET is_default = false WHERE customer_id = ? AND is_default = true";
        String setSql =
                "UPDATE public.vehicles SET is_default = true WHERE id = ? " +
                "RETURNING id, customer_id, registration_number, vehicle_type, make, model, color, " +
                "          is_ev, is_default, created_at, updated_at";

        try (Connection conn = connectionProvider.getConnection()) {
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement clearPs = conn.prepareStatement(clearSql)) {
                    clearPs.setObject(1, customerId);
                    clearPs.executeUpdate();
                }
                try (PreparedStatement setPs = conn.prepareStatement(setSql)) {
                    setPs.setObject(1, vehicleId);
                    try (ResultSet rs = setPs.executeQuery()) {
                        if (!rs.next()) {
                            throw new SQLException("Vehicle not found.");
                        }
                        Vehicle updated = mapRow(rs);
                        conn.commit();
                        return updated;
                    }
                }
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    public boolean deleteVehicle(UUID vehicleId) throws SQLException {
        String sql = "DELETE FROM public.vehicles WHERE id = ?";
        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setObject(1, vehicleId);
            return ps.executeUpdate() > 0;
        }
    }

    private static Vehicle mapRow(ResultSet rs) throws SQLException {
        return new Vehicle(
                rs.getObject("id", UUID.class),
                rs.getObject("customer_id", UUID.class),
                rs.getString("registration_number"),
                rs.getString("vehicle_type"),
                rs.getString("make"),
                rs.getString("model"),
                rs.getString("color"),
                rs.getBoolean("is_ev"),
                rs.getBoolean("is_default"),
                rs.getObject("created_at", OffsetDateTime.class),
                rs.getObject("updated_at", OffsetDateTime.class)
        );
    }

    private static void setNullableString(PreparedStatement ps, int idx, String value) throws SQLException {
        if (value == null || value.isBlank()) {
            ps.setNull(idx, Types.VARCHAR);
        } else {
            ps.setString(idx, value);
        }
    }
}
