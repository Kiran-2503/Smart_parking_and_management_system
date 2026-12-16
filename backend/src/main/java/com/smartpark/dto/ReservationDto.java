package com.smartpark.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Immutable DTO representing a parking reservation with facility, slot, and vehicle details.
 */
public final class ReservationDto {

    private final UUID id;
    private final UUID customerId;
    private final UUID facilityId;
    private final String facilityName;
    private final UUID slotId;
    private final String slotNumber;
    private final String floorName;
    private final UUID vehicleId;
    private final String vehicleRegistration;
    private final String vehicleType;
    private final OffsetDateTime startTime;
    private final OffsetDateTime endTime;
    private final String status;
    private final String bookingReference;
    private final String notes;
    private final OffsetDateTime createdAt;

    public ReservationDto(UUID id, UUID customerId, UUID facilityId, String facilityName,
                          UUID slotId, String slotNumber, String floorName,
                          UUID vehicleId, String vehicleRegistration, String vehicleType,
                          OffsetDateTime startTime, OffsetDateTime endTime,
                          String status, String bookingReference, String notes,
                          OffsetDateTime createdAt) {
        this.id = id;
        this.customerId = customerId;
        this.facilityId = facilityId;
        this.facilityName = facilityName;
        this.slotId = slotId;
        this.slotNumber = slotNumber;
        this.floorName = floorName;
        this.vehicleId = vehicleId;
        this.vehicleRegistration = vehicleRegistration;
        this.vehicleType = vehicleType;
        this.startTime = startTime;
        this.endTime = endTime;
        this.status = status;
        this.bookingReference = bookingReference;
        this.notes = notes;
        this.createdAt = createdAt;
    }

    public UUID getId() { return id; }
    public UUID getCustomerId() { return customerId; }
    public UUID getFacilityId() { return facilityId; }
    public String getFacilityName() { return facilityName; }
    public UUID getSlotId() { return slotId; }
    public String getSlotNumber() { return slotNumber; }
    public String getFloorName() { return floorName; }
    public UUID getVehicleId() { return vehicleId; }
    public String getVehicleRegistration() { return vehicleRegistration; }
    public String getVehicleType() { return vehicleType; }
    public OffsetDateTime getStartTime() { return startTime; }
    public OffsetDateTime getEndTime() { return endTime; }
    public String getStatus() { return status; }
    public String getBookingReference() { return bookingReference; }
    public String getNotes() { return notes; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
}
