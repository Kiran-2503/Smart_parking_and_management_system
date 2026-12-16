package com.smartpark.service;

import com.smartpark.dto.ParkingPassDto;
import com.smartpark.dto.PaymentDto;
import com.smartpark.dto.ReservationDto;
import com.smartpark.model.Profile;
import com.smartpark.model.UserRole;
import com.smartpark.repository.PaymentRepository;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PaymentServiceTest {

    private static final UUID CUST_A = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID CUST_B = UUID.fromString("22222222-2222-2222-2222-222222222222");
    private static final UUID RES_ID = UUID.fromString("77777777-7777-7777-7777-777777777777");

    private static Profile customerA() {
        return new Profile(CUST_A, UserRole.CUSTOMER, "Cust A", null, null, OffsetDateTime.now(), OffsetDateTime.now());
    }

    private static Profile customerB() {
        return new Profile(CUST_B, UserRole.CUSTOMER, "Cust B", null, null, OffsetDateTime.now(), OffsetDateTime.now());
    }

    @Test
    void createsOrderVerifiesSignatureIssuesPassAndPreventsDuplicate() throws SQLException {
        InMemoryPaymentRepo payRepo = new InMemoryPaymentRepo();
        ReservationService resService = new StubReservationService();
        PaymentService service = new PaymentService(payRepo, resService, "test_secret");

        PaymentDto order = service.createOrder(customerA(), RES_ID);
        assertEquals("PENDING", order.getStatus());
        assertEquals(new BigDecimal("100.00"), order.getAmountInr());

        String payId = "pay_123";
        String sig = service.computeSandboxSignature(order.getProviderOrderId(), payId);

        // Invalid signature rejected
        assertThrows(SecurityException.class, () ->
                service.verifyAndCompletePayment(customerA(), order.getId(), order.getProviderOrderId(), payId, "bad_sig", "UPI"));

        // Valid signature succeeds & issues pass
        PaymentDto paid = service.verifyAndCompletePayment(
                customerA(), order.getId(), order.getProviderOrderId(), payId, sig, "UPI");
        assertEquals("PAID", paid.getStatus());
        assertNotNull(paid.getReceiptNumber());

        // Duplicate order blocked
        assertThrows(IllegalStateException.class, () -> service.createOrder(customerA(), RES_ID));

        // Digital pass available
        ParkingPassDto pass = service.getDigitalPass(customerA(), RES_ID);
        assertEquals("PASS-TEST1234", pass.getPassCode());
    }

    @Test
    void blocksCrossCustomerAndNonOwnerAccess() throws SQLException {
        InMemoryPaymentRepo payRepo = new InMemoryPaymentRepo();
        PaymentService service = new PaymentService(payRepo, new StubReservationService(), "test_secret");
        PaymentDto order = service.createOrder(customerA(), RES_ID);

        assertThrows(SecurityException.class, () -> service.listOwnerPayments(customerA()));
        assertThrows(SecurityException.class, () -> service.markPaymentFailed(customerB(), order.getId(), "fail"));
    }

    private static final class StubReservationService extends ReservationService {
        StubReservationService() {
            super(null);
        }

        @Override
        public ReservationDto getReservation(Profile actor, UUID reservationId) {
            OffsetDateTime start = OffsetDateTime.now().plusHours(1);
            return new ReservationDto(
                    RES_ID, CUST_A, UUID.randomUUID(), "Central Hub",
                    UUID.randomUUID(), "A-01", "Level 1",
                    UUID.randomUUID(), "KA01AB1234", "CAR",
                    start, start.plusHours(2),
                    "CONFIRMED", "SP-TEST1234", null, OffsetDateTime.now()
            );
        }
    }

    private static final class InMemoryPaymentRepo extends PaymentRepository {
        private final Map<UUID, PaymentDto> payments = new LinkedHashMap<>();
        private final Map<UUID, ParkingPassDto> passes = new LinkedHashMap<>();

        InMemoryPaymentRepo() {
            super(null);
        }

        @Override
        public Optional<PaymentDto> findPaidByReservationId(UUID reservationId) {
            return payments.values().stream()
                    .filter(p -> p.getReservationId().equals(reservationId) && "PAID".equals(p.getStatus()))
                    .findFirst();
        }

        @Override
        public Optional<PaymentDto> findById(UUID paymentId) {
            return Optional.ofNullable(payments.get(paymentId));
        }

        @Override
        public PaymentDto createPendingPayment(UUID reservationId, UUID customerId, UUID facilityId,
                                               BigDecimal amountInr, String provider, String orderId) {
            UUID id = UUID.randomUUID();
            PaymentDto dto = new PaymentDto(
                    id, reservationId, customerId, facilityId, "Central Hub", "SP-TEST1234",
                    amountInr, "INR", provider, orderId, null, null, "PENDING",
                    null, null, null, OffsetDateTime.now()
            );
            payments.put(id, dto);
            return dto;
        }

        @Override
        public PaymentDto markPaid(UUID paymentId, String providerPaymentId, String method, String receiptNumber) {
            PaymentDto old = payments.get(paymentId);
            PaymentDto paid = new PaymentDto(
                    old.getId(), old.getReservationId(), old.getCustomerId(), old.getFacilityId(),
                    old.getFacilityName(), old.getBookingReference(), old.getAmountInr(), old.getCurrency(),
                    old.getProvider(), old.getProviderOrderId(), providerPaymentId, method, "PAID",
                    receiptNumber, null, OffsetDateTime.now(), old.getCreatedAt()
            );
            payments.put(paymentId, paid);
            return paid;
        }

        @Override
        public PaymentDto markFailed(UUID paymentId, String reason) {
            PaymentDto old = payments.get(paymentId);
            PaymentDto failed = new PaymentDto(
                    old.getId(), old.getReservationId(), old.getCustomerId(), old.getFacilityId(),
                    old.getFacilityName(), old.getBookingReference(), old.getAmountInr(), old.getCurrency(),
                    old.getProvider(), old.getProviderOrderId(), old.getProviderPaymentId(), old.getPaymentMethod(),
                    "FAILED", old.getReceiptNumber(), reason, old.getPaidAt(), old.getCreatedAt()
            );
            payments.put(paymentId, failed);
            return failed;
        }

        @Override
        public void createPassIfAbsent(UUID reservationId, UUID customerId, String tokenHash,
                                       String passCode, OffsetDateTime expiresAt) {
            passes.putIfAbsent(reservationId, new ParkingPassDto(
                    reservationId, "SP-TEST1234", passCode, "Central Hub", "Main Tower",
                    "Level 1", "A-01", "KA01AB1234", OffsetDateTime.now(), expiresAt,
                    "PAID", false, expiresAt
            ));
        }

        @Override
        public Optional<ParkingPassDto> findPassByReservationId(UUID reservationId) {
            return Optional.ofNullable(passes.get(reservationId));
        }

        @Override
        public List<PaymentDto> findByCustomerId(UUID customerId) {
            return List.copyOf(payments.values());
        }

        @Override
        public List<PaymentDto> findByOwnerId(UUID ownerId) {
            return List.of();
        }
    }
}
