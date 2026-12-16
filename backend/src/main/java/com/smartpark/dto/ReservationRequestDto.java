package com.smartpark.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Request DTO for creating a parking reservation.
 */
public final class ReservationRequestDto {

    private final UUID slotId;
    private final UUID vehicleId;
    private final OffsetDateTime startTime;
    private final OffsetDateTime endTime;
    private final String notes;

    public ReservationRequestDto(UUID slotId, UUID vehicleId,
                                 OffsetDateTime startTime, OffsetDateTime endTime, String notes) {
        this.slotId = slotId;
        this.vehicleId = vehicleId;
        this.startTime = startTime;
        this.endTime = endTime;
        this.notes = notes;
    }

    public UUID getSlotId() { return slotId; }
    public UUID getVehicleId() { return vehicleId; }
    public OffsetDateTime getStartTime() { return startTime; }
    public OffsetDateTime getEndTime() { return endTime; }
    public String getNotes() { return notes; }
}
