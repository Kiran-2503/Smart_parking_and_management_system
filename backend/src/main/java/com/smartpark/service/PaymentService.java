package com.smartpark.service;

import com.smartpark.dto.ParkingPassDto;
import com.smartpark.dto.PaymentDto;
import com.smartpark.dto.ReservationDto;
import com.smartpark.model.Profile;
import com.smartpark.model.UserRole;
import com.smartpark.repository.PaymentRepository;
import com.smartpark.security.HmacSignatureUtil;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.security.SecureRandom;
import java.sql.SQLException;
import java.time.Duration;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.UUID;

/**
 * Business service for server-side payment order creation, HMAC signature verification,
 * duplicate payment prevention, and digital QR parking pass generation.
 */
public class PaymentService {

    private static final BigDecimal HOURLY_RATE_INR = new BigDecimal("50.00");
    private static final SecureRandom RANDOM = new SecureRandom();

    private final PaymentRepository paymentRepository;
    private final ReservationService reservationService;
    private final String webhookOrGatewaySecret;

    public PaymentService() {
        this(new PaymentRepository(), new ReservationService(),
                System.getenv("SMARTPARK_RAZORPAY_KEY_SECRET"));
    }

    public PaymentService(PaymentRepository paymentRepository,
                          ReservationService reservationService,
                          String gatewaySecret) {
        this.paymentRepository = paymentRepository;
        this.reservationService = reservationService;
        this.webhookOrGatewaySecret = (gatewaySecret == null || gatewaySecret.isBlank())
                ? "sandbox_dev_secret"
                : gatewaySecret.trim();
    }

    public PaymentDto createOrder(Profile actor, UUID reservationId) throws SQLException {
        ReservationDto res = reservationService.getReservation(actor, reservationId);
        if (!"CONFIRMED".equals(res.getStatus()) && !"PENDING".equals(res.getStatus())) {
            throw new IllegalStateException("Cannot pay for a " + res.getStatus() + " reservation.");
        }
        if (paymentRepository.findPaidByReservationId(reservationId).isPresent()) {
            throw new IllegalStateException("Reservation is already paid.");
        }

        long minutes = Duration.between(res.getStartTime(), res.getEndTime()).toMinutes();
        BigDecimal hours = BigDecimal.valueOf(Math.max(1, (minutes + 59) / 60));
        BigDecimal amountInr = HOURLY_RATE_INR.multiply(hours).setScale(2, RoundingMode.HALF_UP);

        String orderId = "order_sp_" + Long.toHexString(Math.abs(RANDOM.nextLong()));
        String provider = System.getenv("SMARTPARK_RAZORPAY_KEY_ID") != null
                ? "RAZORPAY_TEST"
                : "RAZORPAY_SANDBOX";

        return paymentRepository.createPendingPayment(
                reservationId, actor.getId(), res.getFacilityId(), amountInr, provider, orderId);
    }

    public PaymentDto verifyAndCompletePayment(
            Profile actor, UUID paymentId, String providerOrderId, String providerPaymentId,
            String signature, String method) throws SQLException {
        if (actor == null) {
            throw new SecurityException("Authentication required.");
        }
        PaymentDto payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new NoSuchElementException("Payment record not found."));

        if (actor.getRole() != UserRole.ADMIN && !actor.getId().equals(payment.getCustomerId())) {
            throw new SecurityException("You do not have permission to verify this payment.");
        }
        if ("PAID".equals(payment.getStatus())) {
            return payment; // Idempotent return
        }
        if (!payment.getProviderOrderId().equals(providerOrderId)) {
            throw new IllegalArgumentException("Order ID mismatch.");
        }

        String payload = providerOrderId + "|" + providerPaymentId;
        if (!HmacSignatureUtil.verifyHmacSha256(payload, signature, webhookOrGatewaySecret)) {
            paymentRepository.markFailed(paymentId, "Invalid payment signature.");
            throw new SecurityException("Invalid payment signature.");
        }

        String receipt = "RCP-" + Long.toHexString(Math.abs(RANDOM.nextLong())).toUpperCase();
        PaymentDto paid = paymentRepository.markPaid(
                paymentId, providerPaymentId, method != null ? method : "SANDBOX_UPI", receipt);

        ReservationDto res = reservationService.getReservation(actor, payment.getReservationId());
        String rawToken = UUID.randomUUID() + ":" + res.getBookingReference();
        String tokenHash = HmacSignatureUtil.sha256Hex(rawToken);
        String passCode = "PASS-" + res.getBookingReference().replace("SP-", "");

        paymentRepository.createPassIfAbsent(
                res.getId(), res.getCustomerId(), tokenHash, passCode, res.getEndTime());

        return paid;
    }

    public PaymentDto markPaymentFailed(Profile actor, UUID paymentId, String reason) throws SQLException {
        if (actor == null) {
            throw new SecurityException("Authentication required.");
        }
        PaymentDto payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new NoSuchElementException("Payment record not found."));
        if (actor.getRole() != UserRole.ADMIN && !actor.getId().equals(payment.getCustomerId())) {
            throw new SecurityException("Forbidden.");
        }
        return paymentRepository.markFailed(paymentId, reason != null ? reason : "Payment cancelled or failed.");
    }

    public List<PaymentDto> listMyPayments(Profile actor) throws SQLException {
        if (actor == null) {
            throw new SecurityException("Authentication required.");
        }
        return paymentRepository.findByCustomerId(actor.getId());
    }

    public List<PaymentDto> listOwnerPayments(Profile actor) throws SQLException {
        if (actor == null || (actor.getRole() != UserRole.OWNER && actor.getRole() != UserRole.ADMIN)) {
            throw new SecurityException("Owner or administrator access required.");
        }
        return paymentRepository.findByOwnerId(actor.getId());
    }

    public ParkingPassDto getDigitalPass(Profile actor, UUID reservationId) throws SQLException {
        ReservationDto res = reservationService.getReservation(actor, reservationId);
        return paymentRepository.findPassByReservationId(res.getId())
                .orElseThrow(() -> new NoSuchElementException("Digital pass not yet issued. Complete payment first."));
    }

    /**
     * Helper for sandbox verification in development/testing.
     */
    public String computeSandboxSignature(String orderId, String paymentId) {
        return HmacSignatureUtil.hmacSha256Hex(orderId + "|" + paymentId, webhookOrGatewaySecret);
    }
}
