package com.smartpark.model;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * Domain entity representing a row in public.parking_slots.
 */
public class ParkingSlot extends BaseEntity {

    private UUID sectionId;
    private String slotNumber;
    private String slotType;
    private List<String> compatibleVehicleTypes;
    private String status;
    private BigDecimal posX;
    private BigDecimal posY;
    private BigDecimal posZ;
    private BigDecimal rotationY;
    private BigDecimal width;
    private BigDecimal length;
    private UUID pricingRuleId;
    private boolean hasEvCharger;
    private String chargerConnectorType;
    private BigDecimal chargingPowerKw;
    private BigDecimal chargingRatePerKwh;
    private String chargerStatus;
    private boolean isAccessible;
    private String accessibilityNotes;

    public ParkingSlot() {
    }

    public ParkingSlot(UUID id, UUID sectionId, String slotNumber, String slotType,
                       List<String> compatibleVehicleTypes, String status,
                       BigDecimal posX, BigDecimal posY, BigDecimal posZ,
                       BigDecimal rotationY, BigDecimal width, BigDecimal length,
                       UUID pricingRuleId, OffsetDateTime createdAt, OffsetDateTime updatedAt) {
        super(id, createdAt, updatedAt);
        this.sectionId = sectionId;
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
        this.pricingRuleId = pricingRuleId;
    }

    public UUID getSectionId() { return sectionId; }
    public void setSectionId(UUID sectionId) { this.sectionId = sectionId; }
    public String getSlotNumber() { return slotNumber; }
    public void setSlotNumber(String slotNumber) { this.slotNumber = slotNumber; }
    public String getSlotType() { return slotType; }
    public void setSlotType(String slotType) { this.slotType = slotType; }
    public List<String> getCompatibleVehicleTypes() { return compatibleVehicleTypes; }
    public void setCompatibleVehicleTypes(List<String> compatibleVehicleTypes) {
        this.compatibleVehicleTypes = compatibleVehicleTypes == null
                ? List.of()
                : Collections.unmodifiableList(compatibleVehicleTypes);
    }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public BigDecimal getPosX() { return posX; }
    public void setPosX(BigDecimal posX) { this.posX = posX; }
    public BigDecimal getPosY() { return posY; }
    public void setPosY(BigDecimal posY) { this.posY = posY; }
    public BigDecimal getPosZ() { return posZ; }
    public void setPosZ(BigDecimal posZ) { this.posZ = posZ; }
    public BigDecimal getRotationY() { return rotationY; }
    public void setRotationY(BigDecimal rotationY) { this.rotationY = rotationY; }
    public BigDecimal getWidth() { return width; }
    public void setWidth(BigDecimal width) { this.width = width; }
    public BigDecimal getLength() { return length; }
    public void setLength(BigDecimal length) { this.length = length; }
    public UUID getPricingRuleId() { return pricingRuleId; }
    public void setPricingRuleId(UUID pricingRuleId) { this.pricingRuleId = pricingRuleId; }
    public boolean isHasEvCharger() { return hasEvCharger; }
    public void setHasEvCharger(boolean hasEvCharger) { this.hasEvCharger = hasEvCharger; }
    public String getChargerConnectorType() { return chargerConnectorType; }
    public void setChargerConnectorType(String chargerConnectorType) { this.chargerConnectorType = chargerConnectorType; }
    public BigDecimal getChargingPowerKw() { return chargingPowerKw; }
    public void setChargingPowerKw(BigDecimal chargingPowerKw) { this.chargingPowerKw = chargingPowerKw; }
    public BigDecimal getChargingRatePerKwh() { return chargingRatePerKwh; }
    public void setChargingRatePerKwh(BigDecimal chargingRatePerKwh) { this.chargingRatePerKwh = chargingRatePerKwh; }
    public String getChargerStatus() { return chargerStatus; }
    public void setChargerStatus(String chargerStatus) { this.chargerStatus = chargerStatus; }
    public boolean isAccessible() { return isAccessible; }
    public void setAccessible(boolean accessible) { isAccessible = accessible; }
    public String getAccessibilityNotes() { return accessibilityNotes; }
    public void setAccessibilityNotes(String accessibilityNotes) { this.accessibilityNotes = accessibilityNotes; }
}
