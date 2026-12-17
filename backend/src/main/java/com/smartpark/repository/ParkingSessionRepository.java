package com.smartpark.repository;

import com.smartpark.dto.ParkingSessionDto;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.UUID;

/**
 * JDBC repository for QR-based entry/exit parking sessions.
 */
public class ParkingSessionRepository {

    private final DatabaseConnectionProvider connectionProvider;

    public ParkingSessionRepository() {
        this(new HikariConnectionProvider());
    }

    public ParkingSessionRepository(DatabaseConnectionProvider connectionProvider) {
        this.connectionProvider = connectionProvider;
    }

    public Optional<ParkingSessionDto> lookupByCode(String code) throws SQLException {
        String sql =
                "SELECT ps.id, r.id AS reservation_id, r.booking_reference, " +
                "       pf.id AS facility_id, pf.name AS facility_name, pf.owner_id, " +
                "       psl.id AS slot_id, psl.slot_number, v.registration_number, " +
                "       ps.entry_time, ps.exit_time, ps.status::text AS session_status, " +
                "       r.status::text AS reservation_status, qt.pass_code, r.end_time, r.customer_id " +
                "FROM public.reservations r " +
                "JOIN public.parking_facilities pf ON pf.id = r.facility_id " +
                "JOIN public.parking_slots psl ON psl.id = r.slot_id " +
                "JOIN public.vehicles v ON v.id = r.vehicle_id " +
                "LEFT JOIN public.qr_tokens qt ON qt.reservation_id = r.id " +
                "LEFT JOIN public.parking_sessions ps ON ps.reservation_id = r.id " +
                "WHERE r.booking_reference = ? OR qt.pass_code = ? " +
                "LIMIT 1";

        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, code);
            ps.setString(2, code);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        }
    }

    public ParkingSessionDto processEntry(String code, UUID operatorId, boolean isAdmin) throws SQLException {
        String lockSql =
                "SELECT r.id AS reservation_id, r.facility_id, r.slot_id, r.vehicle_id, " +
                "       r.status::text AS reservation_status, r.end_time, pf.owner_id, " +
                "       ps.id AS existing_session_id " +
                "FROM public.reservations r " +
                "JOIN public.parking_facilities pf ON pf.id = r.facility_id " +
                "LEFT JOIN public.qr_tokens qt ON qt.reservation_id = r.id " +
                "LEFT JOIN public.parking_sessions ps ON ps.reservation_id = r.id " +
                "WHERE r.booking_reference = ? OR qt.pass_code = ? " +
                "FOR UPDATE OF r";

        String insertSessionSql =
                "INSERT INTO public.parking_sessions (reservation_id, facility_id, slot_id, vehicle_id, operator_id, status) " +
                "VALUES (?, ?, ?, ?, ?, 'ACTIVE'::public.session_status)";

        String consumeQrSql =
                "UPDATE public.qr_tokens SET is_consumed = true, consumed_at = now() WHERE reservation_id = ?";

        String occupySlotSql =
                "UPDATE public.parking_slots SET status = 'OCCUPIED'::public.slot_status WHERE id = ?";

        try (Connection conn = connectionProvider.getConnection()) {
            conn.setAutoCommit(false);
            try {
                UUID reservationId;
                UUID facilityId;
                UUID slotId;
                UUID vehicleId;

                try (PreparedStatement ps = conn.prepareStatement(lockSql)) {
                    ps.setString(1, code);
                    ps.setString(2, code);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new NoSuchElementException("Invalid QR code or booking reference.");
                        }
                        UUID ownerId = rs.getObject("owner_id", UUID.class);
                        if (!isAdmin && !operatorId.equals(ownerId)) {
                            throw new SecurityException("You are not authorized to scan for this facility.");
                        }
                        String resStatus = rs.getString("reservation_status");
                        if (!"CONFIRMED".equals(resStatus)) {
                            throw new IllegalStateException("Reservation is " + resStatus + " and cannot enter.");
                        }
                        OffsetDateTime endTime = rs.getObject("end_time", OffsetDateTime.class);
                        if (endTime != null && endTime.isBefore(OffsetDateTime.now())) {
                            throw new IllegalStateException("Reservation has expired.");
                        }
                        if (rs.getObject("existing_session_id") != null) {
                            throw new IllegalStateException("Vehicle entry has already been recorded for this booking.");
                        }

                        reservationId = rs.getObject("reservation_id", UUID.class);
                        facilityId = rs.getObject("facility_id", UUID.class);
                        slotId = rs.getObject("slot_id", UUID.class);
                        vehicleId = rs.getObject("vehicle_id", UUID.class);
                    }
                }

                try (PreparedStatement ps = conn.prepareStatement(insertSessionSql)) {
                    ps.setObject(1, reservationId);
                    ps.setObject(2, facilityId);
                    ps.setObject(3, slotId);
                    ps.setObject(4, vehicleId);
                    ps.setObject(5, operatorId);
                    ps.executeUpdate();
                }

                try (PreparedStatement ps = conn.prepareStatement(consumeQrSql)) {
                    ps.setObject(1, reservationId);
                    ps.executeUpdate();
                }

                try (PreparedStatement ps = conn.prepareStatement(occupySlotSql)) {
                    ps.setObject(1, slotId);
                    ps.executeUpdate();
                }

                conn.commit();
                return lookupByCode(code).orElseThrow(() -> new SQLException("Failed to reload session."));
            } catch (SQLException | RuntimeException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    public ParkingSessionDto processExit(String code, UUID operatorId, boolean isAdmin) throws SQLException {
        String lockSql =
                "SELECT ps.id AS session_id, ps.status::text AS session_status, " +
                "       r.id AS reservation_id, r.slot_id, pf.owner_id " +
                "FROM public.reservations r " +
                "JOIN public.parking_facilities pf ON pf.id = r.facility_id " +
                "LEFT JOIN public.qr_tokens qt ON qt.reservation_id = r.id " +
                "LEFT JOIN public.parking_sessions ps ON ps.reservation_id = r.id " +
                "WHERE r.booking_reference = ? OR qt.pass_code = ? " +
                "FOR UPDATE OF r";

        String completeSessionSql =
                "UPDATE public.parking_sessions SET exit_time = now(), status = 'COMPLETED'::public.session_status " +
                "WHERE id = ?";

        String completeResSql =
                "UPDATE public.reservations SET status = 'COMPLETED'::public.reservation_status WHERE id = ?";

        String hasUpcomingOverlapSql =
                "SELECT EXISTS (" +
                "  SELECT 1 FROM public.reservations " +
                "  WHERE slot_id = ? AND id <> ? AND status = 'CONFIRMED' " +
                "    AND start_time <= now() AND end_time > now()" +
                ")";

        String updateSlotSql =
                "UPDATE public.parking_slots SET status = ?::public.slot_status WHERE id = ?";

        try (Connection conn = connectionProvider.getConnection()) {
            conn.setAutoCommit(false);
            try {
                UUID sessionId;
                UUID reservationId;
                UUID slotId;

                try (PreparedStatement ps = conn.prepareStatement(lockSql)) {
                    ps.setString(1, code);
                    ps.setString(2, code);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new NoSuchElementException("Invalid QR code or booking reference.");
                        }
                        UUID ownerId = rs.getObject("owner_id", UUID.class);
                        if (!isAdmin && !operatorId.equals(ownerId)) {
                            throw new SecurityException("You are not authorized to scan for this facility.");
                        }
                        sessionId = rs.getObject("session_id", UUID.class);
                        if (sessionId == null) {
                            throw new IllegalStateException("Cannot process exit before vehicle entry.");
                        }
                        String sessionStatus = rs.getString("session_status");
                        if (!"ACTIVE".equals(sessionStatus)) {
                            throw new IllegalStateException("Session is already " + sessionStatus + ".");
                        }
                        reservationId = rs.getObject("reservation_id", UUID.class);
                        slotId = rs.getObject("slot_id", UUID.class);
                    }
                }

                try (PreparedStatement ps = conn.prepareStatement(completeSessionSql)) {
                    ps.setObject(1, sessionId);
                    ps.executeUpdate();
                }

                try (PreparedStatement ps = conn.prepareStatement(completeResSql)) {
                    ps.setObject(1, reservationId);
                    ps.executeUpdate();
                }

                boolean keepReserved = false;
                try (PreparedStatement ps = conn.prepareStatement(hasUpcomingOverlapSql)) {
                    ps.setObject(1, slotId);
                    ps.setObject(2, reservationId);
                    try (ResultSet rs = ps.executeQuery()) {
                        keepReserved = rs.next() && rs.getBoolean(1);
                    }
                }

                try (PreparedStatement ps = conn.prepareStatement(updateSlotSql)) {
                    ps.setString(1, keepReserved ? "RESERVED" : "AVAILABLE");
                    ps.setObject(2, slotId);
                    ps.executeUpdate();
                }

                conn.commit();
                return lookupByCode(code).orElseThrow(() -> new SQLException("Failed to reload session."));
            } catch (SQLException | RuntimeException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    public List<ParkingSessionDto> findRecentByOwnerId(UUID ownerId) throws SQLException {
        String sql =
                "SELECT ps.id, r.id AS reservation_id, r.booking_reference, " +
                "       pf.id AS facility_id, pf.name AS facility_name, pf.owner_id, " +
                "       psl.id AS slot_id, psl.slot_number, v.registration_number, " +
                "       ps.entry_time, ps.exit_time, ps.status::text AS session_status, " +
                "       r.status::text AS reservation_status, qt.pass_code, r.customer_id " +
                "FROM public.parking_sessions ps " +
                "JOIN public.reservations r ON r.id = ps.reservation_id " +
                "JOIN public.parking_facilities pf ON pf.id = ps.facility_id " +
                "JOIN public.parking_slots psl ON psl.id = ps.slot_id " +
                "JOIN public.vehicles v ON v.id = ps.vehicle_id " +
                "LEFT JOIN public.qr_tokens qt ON qt.reservation_id = r.id " +
                "WHERE pf.owner_id = ? " +
                "ORDER BY ps.updated_at DESC LIMIT 50";

        List<ParkingSessionDto> list = new ArrayList<>();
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

    private static ParkingSessionDto mapRow(ResultSet rs) throws SQLException {
        ParkingSessionDto dto = new ParkingSessionDto(
                rs.getObject("id", UUID.class),
                rs.getObject("reservation_id", UUID.class),
                rs.getString("booking_reference"),
                rs.getObject("facility_id", UUID.class),
                rs.getString("facility_name"),
                rs.getObject("slot_id", UUID.class),
                rs.getString("slot_number"),
                rs.getString("registration_number"),
                rs.getObject("entry_time", OffsetDateTime.class),
                rs.getObject("exit_time", OffsetDateTime.class),
                rs.getString("session_status"),
                rs.getString("reservation_status"),
                rs.getString("pass_code")
        );
        dto.setCustomerId(rs.getObject("customer_id", UUID.class));
        return dto;
    }
}
