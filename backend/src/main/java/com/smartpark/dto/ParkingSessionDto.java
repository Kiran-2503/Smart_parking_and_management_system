package com.smartpark.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Immutable DTO representing a parking entry/exit session and its associated booking.
 */
public final class ParkingSessionDto {

    private final UUID id;
    private final UUID reservationId;
    private final String bookingReference;
    private final UUID facilityId;
    private final String facilityName;
    private final UUID slotId;
    private final String slotNumber;
    private final String vehicleRegistration;
    private final OffsetDateTime entryTime;
    private final OffsetDateTime exitTime;
    private final String status;
    private final String reservationStatus;
    private final String passCode;
    private UUID customerId;

    public ParkingSessionDto(UUID id, UUID reservationId, String bookingReference,
                             UUID facilityId, String facilityName, UUID slotId,
                             String slotNumber, String vehicleRegistration,
                             OffsetDateTime entryTime, OffsetDateTime exitTime,
                             String status, String reservationStatus, String passCode) {
        this.id = id;
        this.reservationId = reservationId;
        this.bookingReference = bookingReference;
        this.facilityId = facilityId;
        this.facilityName = facilityName;
        this.slotId = slotId;
        this.slotNumber = slotNumber;
        this.vehicleRegistration = vehicleRegistration;
        this.entryTime = entryTime;
        this.exitTime = exitTime;
        this.status = status;
        this.reservationStatus = reservationStatus;
        this.passCode = passCode;
    }

    public UUID getId() { return id; }
    public UUID getReservationId() { return reservationId; }
    public String getBookingReference() { return bookingReference; }
    public UUID getFacilityId() { return facilityId; }
    public String getFacilityName() { return facilityName; }
    public UUID getSlotId() { return slotId; }
    public String getSlotNumber() { return slotNumber; }
    public String getVehicleRegistration() { return vehicleRegistration; }
    public OffsetDateTime getEntryTime() { return entryTime; }
    public OffsetDateTime getExitTime() { return exitTime; }
    public String getStatus() { return status; }
    public String getReservationStatus() { return reservationStatus; }
    public String getPassCode() { return passCode; }
    public UUID getCustomerId() { return customerId; }
    public void setCustomerId(UUID customerId) { this.customerId = customerId; }
}
