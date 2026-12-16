package com.smartpark.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Immutable DTO representing a customer's digital QR parking pass.
 */
public final class ParkingPassDto {

    private final UUID reservationId;
    private final String bookingReference;
    private final String passCode;
    private final String facilityName;
    private final String buildingName;
    private final String floorName;
    private final String slotNumber;
    private final String vehicleRegistration;
    private final OffsetDateTime startTime;
    private final OffsetDateTime endTime;
    private final String paymentStatus;
    private final boolean isConsumed;
    private final OffsetDateTime expiresAt;

    public ParkingPassDto(UUID reservationId, String bookingReference, String passCode,
                          String facilityName, String buildingName, String floorName,
                          String slotNumber, String vehicleRegistration,
                          OffsetDateTime startTime, OffsetDateTime endTime,
                          String paymentStatus, boolean isConsumed, OffsetDateTime expiresAt) {
        this.reservationId = reservationId;
        this.bookingReference = bookingReference;
        this.passCode = passCode;
        this.facilityName = facilityName;
        this.buildingName = buildingName;
        this.floorName = floorName;
        this.slotNumber = slotNumber;
        this.vehicleRegistration = vehicleRegistration;
        this.startTime = startTime;
        this.endTime = endTime;
        this.paymentStatus = paymentStatus;
        this.isConsumed = isConsumed;
        this.expiresAt = expiresAt;
    }

    public UUID getReservationId() { return reservationId; }
    public String getBookingReference() { return bookingReference; }
    public String getPassCode() { return passCode; }
    public String getFacilityName() { return facilityName; }
    public String getBuildingName() { return buildingName; }
    public String getFloorName() { return floorName; }
    public String getSlotNumber() { return slotNumber; }
    public String getVehicleRegistration() { return vehicleRegistration; }
    public OffsetDateTime getStartTime() { return startTime; }
    public OffsetDateTime getEndTime() { return endTime; }
    public String getPaymentStatus() { return paymentStatus; }
    public boolean isConsumed() { return isConsumed; }
    public OffsetDateTime getExpiresAt() { return expiresAt; }
}
