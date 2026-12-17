package com.smartpark.repository;

import com.smartpark.dto.ReservationDto;
import com.smartpark.dto.ReservationRequestDto;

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
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.UUID;

/**
 * JDBC repository for atomic, concurrency-safe parking reservations.
 */
public class ReservationRepository {

    private final DatabaseConnectionProvider connectionProvider;

    public ReservationRepository() {
        this(new HikariConnectionProvider());
    }

    public ReservationRepository(DatabaseConnectionProvider connectionProvider) {
        this.connectionProvider = connectionProvider;
    }

    public ReservationDto createReservation(UUID customerId, ReservationRequestDto req, String bookingRef)
            throws SQLException {
        String lockSlotSql =
                "SELECT psl.id, psl.status::text AS slot_status, psl.compatible_vehicle_types, " +
                "       pf.id AS facility_id, pf.approval_status::text AS approval_status " +
                "FROM public.parking_slots psl " +
                "JOIN public.parking_sections psec ON psec.id = psl.section_id " +
                "JOIN public.parking_floors pfl ON pfl.id = psec.floor_id " +
                "JOIN public.parking_buildings pb ON pb.id = pfl.building_id " +
                "JOIN public.parking_facilities pf ON pf.id = pb.facility_id " +
                "WHERE psl.id = ? " +
                "FOR UPDATE OF psl";

        String checkVehicleSql =
                "SELECT id, customer_id, vehicle_type FROM public.vehicles WHERE id = ?";

        String overlapSql =
                "SELECT EXISTS (" +
                "  SELECT 1 FROM public.reservations " +
                "  WHERE slot_id = ? " +
                "    AND status IN ('PENDING', 'CONFIRMED') " +
                "    AND tstzrange(start_time, end_time, '[)') && tstzrange(?, ?, '[)')" +
                ")";

        String insertSql =
                "INSERT INTO public.reservations " +
                "  (customer_id, facility_id, slot_id, vehicle_id, start_time, end_time, status, booking_reference, notes) " +
                "VALUES (?, ?, ?, ?, ?, ?, 'CONFIRMED'::public.reservation_status, ?, ?) " +
                "RETURNING id";

        try (Connection conn = connectionProvider.getConnection()) {
            conn.setAutoCommit(false);
            try {
                UUID facilityId;
                String slotStatus;
                List<String> compatibleTypes;
                String approvalStatus;

                try (PreparedStatement ps = conn.prepareStatement(lockSlotSql)) {
                    ps.setObject(1, req.getSlotId());
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new NoSuchElementException("Parking slot not found.");
                        }
                        facilityId = rs.getObject("facility_id", UUID.class);
                        slotStatus = rs.getString("slot_status");
                        approvalStatus = rs.getString("approval_status");
                        Array arr = rs.getArray("compatible_vehicle_types");
                        compatibleTypes = arr != null && arr.getArray() instanceof String[] s
                                ? Arrays.asList(s)
                                : List.of();
                    }
                }

                if (!"APPROVED".equals(approvalStatus)) {
                    throw new IllegalStateException("Cannot reserve a slot in an unapproved facility.");
                }
                if (!"AVAILABLE".equals(slotStatus)) {
                    throw new IllegalStateException("Selected slot is currently " + slotStatus + " and cannot be reserved.");
                }

                String vehicleType;
                try (PreparedStatement ps = conn.prepareStatement(checkVehicleSql)) {
                    ps.setObject(1, req.getVehicleId());
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new NoSuchElementException("Vehicle not found.");
                        }
                        UUID vehOwner = rs.getObject("customer_id", UUID.class);
                        if (!customerId.equals(vehOwner)) {
                            throw new SecurityException("You can only reserve using your own registered vehicle.");
                        }
                        vehicleType = rs.getString("vehicle_type");
                    }
                }

                if (!compatibleTypes.contains(vehicleType)) {
                    throw new IllegalArgumentException(
                            "Vehicle type " + vehicleType + " is not compatible with this slot.");
                }

                try (PreparedStatement ps = conn.prepareStatement(overlapSql)) {
                    ps.setObject(1, req.getSlotId());
                    ps.setObject(2, req.getStartTime());
                    ps.setObject(3, req.getEndTime());
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next() && rs.getBoolean(1)) {
                            throw new IllegalStateException("Slot is already reserved for the selected time window.");
                        }
                    }
                }

                UUID newId;
                try (PreparedStatement ps = conn.prepareStatement(insertSql)) {
                    ps.setObject(1, customerId);
                    ps.setObject(2, facilityId);
                    ps.setObject(3, req.getSlotId());
                    ps.setObject(4, req.getVehicleId());
                    ps.setObject(5, req.getStartTime());
                    ps.setObject(6, req.getEndTime());
                    ps.setString(7, bookingRef);
                    if (req.getNotes() == null || req.getNotes().isBlank()) {
                        ps.setNull(8, Types.VARCHAR);
                    } else {
                        ps.setString(8, req.getNotes().trim());
                    }
                    try (ResultSet rs = ps.executeQuery()) {
                        rs.next();
                        newId = rs.getObject("id", UUID.class);
                    }
                }

                conn.commit();
                return findById(newId).orElseThrow(() -> new SQLException("Failed to reload reservation."));
            } catch (SQLException ex) {
                conn.rollback();
                if ("23P01".equals(ex.getSQLState())) {
                    throw new IllegalStateException("Slot is already reserved for the selected time window.");
                }
                throw ex;
            } catch (RuntimeException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    public List<ReservationDto> findByCustomerId(UUID customerId) throws SQLException {
        String sql = baseSelectSql() + " WHERE r.customer_id = ? ORDER BY r.start_time DESC";
        return queryList(sql, customerId);
    }

    public List<ReservationDto> findByOwnerId(UUID ownerId) throws SQLException {
        String sql = baseSelectSql() + " WHERE pf.owner_id = ? ORDER BY r.start_time DESC";
        return queryList(sql, ownerId);
    }

    public List<java.time.OffsetDateTime[]> findUpcomingBookedWindowsBySlotId(UUID slotId) throws SQLException {
        String sql =
                "SELECT start_time, end_time " +
                "FROM public.reservations " +
                "WHERE slot_id = ? " +
                "  AND status IN ('PENDING', 'CONFIRMED') " +
                "  AND end_time > now() " +
                "ORDER BY start_time ASC";
        List<java.time.OffsetDateTime[]> windows = new ArrayList<>();
        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setObject(1, slotId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    windows.add(new java.time.OffsetDateTime[]{
                            rs.getObject("start_time", java.time.OffsetDateTime.class),
                            rs.getObject("end_time", java.time.OffsetDateTime.class)
                    });
                }
            }
        }
        return windows;
    }

    public Optional<ReservationDto> findById(UUID reservationId) throws SQLException {
        String sql = baseSelectSql() + " WHERE r.id = ?";
        List<ReservationDto> list = queryList(sql, reservationId);
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    public ReservationDto cancelReservation(UUID reservationId) throws SQLException {
        String sql =
                "UPDATE public.reservations " +
                "SET status = 'CANCELLED'::public.reservation_status " +
                "WHERE id = ? AND status IN ('PENDING', 'CONFIRMED')";
        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setObject(1, reservationId);
            if (ps.executeUpdate() == 0) {
                throw new IllegalStateException("Reservation cannot be cancelled.");
            }
        }
        return findById(reservationId).orElseThrow(() -> new SQLException("Failed to reload reservation."));
    }

    private List<ReservationDto> queryList(String sql, UUID param) throws SQLException {
        List<ReservationDto> list = new ArrayList<>();
        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setObject(1, param);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    private static String baseSelectSql() {
        return "SELECT r.id, r.customer_id, r.facility_id, pf.name AS facility_name, " +
               "       r.slot_id, psl.slot_number, pfl.name AS floor_name, " +
               "       r.vehicle_id, v.registration_number, v.vehicle_type, " +
               "       r.start_time, r.end_time, r.status::text AS status, " +
               "       r.booking_reference, r.notes, r.created_at " +
               "FROM public.reservations r " +
               "JOIN public.parking_facilities pf ON pf.id = r.facility_id " +
               "JOIN public.parking_slots psl ON psl.id = r.slot_id " +
               "JOIN public.parking_sections psec ON psec.id = psl.section_id " +
               "JOIN public.parking_floors pfl ON pfl.id = psec.floor_id " +
               "JOIN public.vehicles v ON v.id = r.vehicle_id";
    }

    private static ReservationDto mapRow(ResultSet rs) throws SQLException {
        return new ReservationDto(
                rs.getObject("id", UUID.class),
                rs.getObject("customer_id", UUID.class),
                rs.getObject("facility_id", UUID.class),
                rs.getString("facility_name"),
                rs.getObject("slot_id", UUID.class),
                rs.getString("slot_number"),
                rs.getString("floor_name"),
                rs.getObject("vehicle_id", UUID.class),
                rs.getString("registration_number"),
                rs.getString("vehicle_type"),
                rs.getObject("start_time", OffsetDateTime.class),
                rs.getObject("end_time", OffsetDateTime.class),
                rs.getString("status"),
                rs.getString("booking_reference"),
                rs.getString("notes"),
                rs.getObject("created_at", OffsetDateTime.class)
        );
    }
}
