package com.smartpark.dto;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Immutable DTO representing a payment transaction and receipt metadata.
 */
public final class PaymentDto {

    private final UUID id;
    private final UUID reservationId;
    private final UUID customerId;
    private final UUID facilityId;
    private final String facilityName;
    private final String bookingReference;
    private final BigDecimal amountInr;
    private final String currency;
    private final String provider;
    private final String providerOrderId;
    private final String providerPaymentId;
    private final String paymentMethod;
    private final String status;
    private final String receiptNumber;
    private final String failureReason;
    private final OffsetDateTime paidAt;
    private final OffsetDateTime createdAt;

    public PaymentDto(UUID id, UUID reservationId, UUID customerId, UUID facilityId,
                      String facilityName, String bookingReference, BigDecimal amountInr,
                      String currency, String provider, String providerOrderId,
                      String providerPaymentId, String paymentMethod, String status,
                      String receiptNumber, String failureReason,
                      OffsetDateTime paidAt, OffsetDateTime createdAt) {
        this.id = id;
        this.reservationId = reservationId;
        this.customerId = customerId;
        this.facilityId = facilityId;
        this.facilityName = facilityName;
        this.bookingReference = bookingReference;
        this.amountInr = amountInr;
        this.currency = currency;
        this.provider = provider;
        this.providerOrderId = providerOrderId;
        this.providerPaymentId = providerPaymentId;
        this.paymentMethod = paymentMethod;
        this.status = status;
        this.receiptNumber = receiptNumber;
        this.failureReason = failureReason;
        this.paidAt = paidAt;
        this.createdAt = createdAt;
    }

    public UUID getId() { return id; }
    public UUID getReservationId() { return reservationId; }
    public UUID getCustomerId() { return customerId; }
    public UUID getFacilityId() { return facilityId; }
    public String getFacilityName() { return facilityName; }
    public String getBookingReference() { return bookingReference; }
    public BigDecimal getAmountInr() { return amountInr; }
    public String getCurrency() { return currency; }
    public String getProvider() { return provider; }
    public String getProviderOrderId() { return providerOrderId; }
    public String getProviderPaymentId() { return providerPaymentId; }
    public String getPaymentMethod() { return paymentMethod; }
    public String getStatus() { return status; }
    public String getReceiptNumber() { return receiptNumber; }
    public String getFailureReason() { return failureReason; }
    public OffsetDateTime getPaidAt() { return paidAt; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
}
