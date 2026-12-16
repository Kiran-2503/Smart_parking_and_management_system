package com.smartpark.dto;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;

/**
 * Request DTO for creating or updating a parking slot and its 3D coordinates.
 */
public final class SlotRequestDto {

    private final String slotNumber;
    private final String slotType;
    private final List<String> compatibleVehicleTypes;
    private final String status;
    private final BigDecimal posX;
    private final BigDecimal posY;
    private final BigDecimal posZ;
    private final BigDecimal rotationY;
    private final BigDecimal width;
    private final BigDecimal length;

    public SlotRequestDto(String slotNumber, String slotType, List<String> compatibleVehicleTypes,
                          String status, BigDecimal posX, BigDecimal posY, BigDecimal posZ,
                          BigDecimal rotationY, BigDecimal width, BigDecimal length) {
        this.slotNumber = slotNumber;
        this.slotType = slotType;
        this.compatibleVehicleTypes = compatibleVehicleTypes == null
                ? List.of()
                : Collections.unmodifiableList(compatibleVehicleTypes);
        this.status = status;
        this.posX = posX;
        this.posY = posY;
        this.posZ = posZ;
        this.rotationY = rotationY;
        this.width = width;
        this.length = length;
    }

    public String getSlotNumber() { return slotNumber; }
    public String getSlotType() { return slotType; }
    public List<String> getCompatibleVehicleTypes() { return compatibleVehicleTypes; }
    public String getStatus() { return status; }
    public BigDecimal getPosX() { return posX; }
    public BigDecimal getPosY() { return posY; }
    public BigDecimal getPosZ() { return posZ; }
    public BigDecimal getRotationY() { return rotationY; }
    public BigDecimal getWidth() { return width; }
    public BigDecimal getLength() { return length; }
}
