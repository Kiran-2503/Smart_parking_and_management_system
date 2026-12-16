package com.smartpark.repository;

import com.smartpark.dto.ParkingPassDto;
import com.smartpark.dto.PaymentDto;

import java.math.BigDecimal;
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
 * JDBC repository for payments and digital QR parking passes.
 */
public class PaymentRepository {

    private final DatabaseConnectionProvider connectionProvider;

    public PaymentRepository() {
        this(new HikariConnectionProvider());
    }

    public PaymentRepository(DatabaseConnectionProvider connectionProvider) {
        this.connectionProvider = connectionProvider;
    }

    public Optional<PaymentDto> findPaidByReservationId(UUID reservationId) throws SQLException {
        String sql = basePaymentSql() + " WHERE p.reservation_id = ? AND p.status = 'PAID' LIMIT 1";
        List<PaymentDto> list = queryPayments(sql, reservationId);
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    public Optional<PaymentDto> findById(UUID paymentId) throws SQLException {
        String sql = basePaymentSql() + " WHERE p.id = ?";
        List<PaymentDto> list = queryPayments(sql, paymentId);
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    public List<PaymentDto> findByCustomerId(UUID customerId) throws SQLException {
        String sql = basePaymentSql() + " WHERE p.customer_id = ? ORDER BY p.created_at DESC";
        return queryPayments(sql, customerId);
    }

    public List<PaymentDto> findByOwnerId(UUID ownerId) throws SQLException {
        String sql = basePaymentSql() + " WHERE pf.owner_id = ? ORDER BY p.created_at DESC";
        return queryPayments(sql, ownerId);
    }

    public PaymentDto createPendingPayment(UUID reservationId, UUID customerId, UUID facilityId,
                                           BigDecimal amountInr, String provider, String orderId)
            throws SQLException {
        String sql =
                "INSERT INTO public.payments " +
                "  (reservation_id, customer_id, facility_id, amount_inr, currency, provider, provider_order_id, status) " +
                "VALUES (?, ?, ?, ?, 'INR', ?, ?, 'PENDING'::public.payment_status) " +
                "RETURNING id";
        UUID newId;
        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setObject(1, reservationId);
            ps.setObject(2, customerId);
            ps.setObject(3, facilityId);
            ps.setBigDecimal(4, amountInr);
            ps.setString(5, provider);
            ps.setString(6, orderId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                newId = rs.getObject("id", UUID.class);
            }
        }
        return findById(newId).orElseThrow(() -> new SQLException("Failed to reload payment."));
    }

    public PaymentDto markPaid(UUID paymentId, String providerPaymentId, String method, String receiptNumber)
            throws SQLException {
        String sql =
                "UPDATE public.payments " +
                "SET status = 'PAID'::public.payment_status, provider_payment_id = ?, " +
                "    payment_method = ?, receipt_number = ?, paid_at = now(), failure_reason = NULL " +
                "WHERE id = ? AND status <> 'PAID'";
        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, providerPaymentId);
            ps.setString(2, method);
            ps.setString(3, receiptNumber);
            ps.setObject(4, paymentId);
            if (ps.executeUpdate() == 0) {
                throw new IllegalStateException("Payment is already paid or cannot be updated.");
            }
        }
        return findById(paymentId).orElseThrow(() -> new SQLException("Failed to reload paid payment."));
    }

    public PaymentDto markFailed(UUID paymentId, String reason) throws SQLException {
        String sql =
                "UPDATE public.payments " +
                "SET status = 'FAILED'::public.payment_status, failure_reason = ? " +
                "WHERE id = ? AND status = 'PENDING'";
        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, reason);
            ps.setObject(2, paymentId);
            ps.executeUpdate();
        }
        return findById(paymentId).orElseThrow(() -> new SQLException("Failed to reload failed payment."));
    }

    public void createPassIfAbsent(UUID reservationId, UUID customerId, String tokenHash,
                                   String passCode, OffsetDateTime expiresAt) throws SQLException {
        String sql =
                "INSERT INTO public.qr_tokens (reservation_id, customer_id, token_hash, pass_code, expires_at) " +
                "VALUES (?, ?, ?, ?, ?) " +
                "ON CONFLICT (reservation_id) DO NOTHING";
        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setObject(1, reservationId);
            ps.setObject(2, customerId);
            ps.setString(3, tokenHash);
            ps.setString(4, passCode);
            ps.setObject(5, expiresAt);
            ps.executeUpdate();
        }
    }

    public Optional<ParkingPassDto> findPassByReservationId(UUID reservationId) throws SQLException {
        String sql =
                "SELECT r.id AS reservation_id, r.booking_reference, qt.pass_code, " +
                "       pf.name AS facility_name, pb.name AS building_name, pfl.name AS floor_name, " +
                "       psl.slot_number, v.registration_number, r.start_time, r.end_time, " +
                "       COALESCE(pay.status::text, 'PENDING') AS payment_status, " +
                "       qt.is_consumed, qt.expires_at " +
                "FROM public.qr_tokens qt " +
                "JOIN public.reservations r ON r.id = qt.reservation_id " +
                "JOIN public.parking_facilities pf ON pf.id = r.facility_id " +
                "JOIN public.parking_slots psl ON psl.id = r.slot_id " +
                "JOIN public.parking_sections psec ON psec.id = psl.section_id " +
                "JOIN public.parking_floors pfl ON pfl.id = psec.floor_id " +
                "JOIN public.parking_buildings pb ON pb.id = pfl.building_id " +
                "JOIN public.vehicles v ON v.id = r.vehicle_id " +
                "LEFT JOIN public.payments pay ON pay.reservation_id = r.id AND pay.status = 'PAID' " +
                "WHERE r.id = ?";

        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setObject(1, reservationId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                return Optional.of(new ParkingPassDto(
                        rs.getObject("reservation_id", UUID.class),
                        rs.getString("booking_reference"),
                        rs.getString("pass_code"),
                        rs.getString("facility_name"),
                        rs.getString("building_name"),
                        rs.getString("floor_name"),
                        rs.getString("slot_number"),
                        rs.getString("registration_number"),
                        rs.getObject("start_time", OffsetDateTime.class),
                        rs.getObject("end_time", OffsetDateTime.class),
                        rs.getString("payment_status"),
                        rs.getBoolean("is_consumed"),
                        rs.getObject("expires_at", OffsetDateTime.class)
                ));
            }
        }
    }

    private List<PaymentDto> queryPayments(String sql, UUID param) throws SQLException {
        List<PaymentDto> list = new ArrayList<>();
        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setObject(1, param);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapPayment(rs));
                }
            }
        }
        return list;
    }

    private static String basePaymentSql() {
        return "SELECT p.id, p.reservation_id, p.customer_id, p.facility_id, " +
               "       pf.name AS facility_name, r.booking_reference, " +
               "       p.amount_inr, p.currency, p.provider, p.provider_order_id, " +
               "       p.provider_payment_id, p.payment_method, p.status::text AS status, " +
               "       p.receipt_number, p.failure_reason, p.paid_at, p.created_at " +
               "FROM public.payments p " +
               "JOIN public.reservations r ON r.id = p.reservation_id " +
               "JOIN public.parking_facilities pf ON pf.id = p.facility_id";
    }

    private static PaymentDto mapPayment(ResultSet rs) throws SQLException {
        return new PaymentDto(
                rs.getObject("id", UUID.class),
                rs.getObject("reservation_id", UUID.class),
                rs.getObject("customer_id", UUID.class),
                rs.getObject("facility_id", UUID.class),
                rs.getString("facility_name"),
                rs.getString("booking_reference"),
                rs.getBigDecimal("amount_inr"),
                rs.getString("currency"),
                rs.getString("provider"),
                rs.getString("provider_order_id"),
                rs.getString("provider_payment_id"),
                rs.getString("payment_method"),
                rs.getString("status"),
                rs.getString("receipt_number"),
                rs.getString("failure_reason"),
                rs.getObject("paid_at", OffsetDateTime.class),
                rs.getObject("created_at", OffsetDateTime.class)
        );
    }
}
