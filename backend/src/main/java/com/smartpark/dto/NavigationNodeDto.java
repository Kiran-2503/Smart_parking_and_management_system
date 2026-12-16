package com.smartpark.dto;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Immutable DTO representing a node in the indoor navigation graph.
 */
public final class NavigationNodeDto {

    private final UUID id;
    private final UUID buildingId;
    private final UUID floorId;
    private final int floorNumber;
    private final String floorName;
    private final String nodeType;
    private final String label;
    private final BigDecimal posX;
    private final BigDecimal posY;
    private final BigDecimal posZ;
    private final boolean isAccessible;
    private final UUID slotId;

    public NavigationNodeDto(UUID id, UUID buildingId, UUID floorId, int floorNumber,
                             String floorName, String nodeType, String label,
                             BigDecimal posX, BigDecimal posY, BigDecimal posZ,
                             boolean isAccessible, UUID slotId) {
        this.id = id;
        this.buildingId = buildingId;
        this.floorId = floorId;
        this.floorNumber = floorNumber;
        this.floorName = floorName;
        this.nodeType = nodeType;
        this.label = label;
        this.posX = posX;
        this.posY = posY;
        this.posZ = posZ;
        this.isAccessible = isAccessible;
        this.slotId = slotId;
    }

    public UUID getId() { return id; }
    public UUID getBuildingId() { return buildingId; }
    public UUID getFloorId() { return floorId; }
    public int getFloorNumber() { return floorNumber; }
    public String getFloorName() { return floorName; }
    public String getNodeType() { return nodeType; }
    public String getLabel() { return label; }
    public BigDecimal getPosX() { return posX; }
    public BigDecimal getPosY() { return posY; }
    public BigDecimal getPosZ() { return posZ; }
    public boolean isAccessible() { return isAccessible; }
    public UUID getSlotId() { return slotId; }
}
