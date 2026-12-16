package com.smartpark.dto;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Immutable DTO representing a walkable edge between two indoor navigation nodes.
 */
public final class NavigationEdgeDto {

    private final UUID id;
    private final UUID buildingId;
    private final UUID fromNodeId;
    private final UUID toNodeId;
    private final BigDecimal weight;
    private final boolean isAccessible;
    private final String instruction;
    private final boolean bidirectional;

    public NavigationEdgeDto(UUID id, UUID buildingId, UUID fromNodeId, UUID toNodeId,
                             BigDecimal weight, boolean isAccessible, String instruction,
                             boolean bidirectional) {
        this.id = id;
        this.buildingId = buildingId;
        this.fromNodeId = fromNodeId;
        this.toNodeId = toNodeId;
        this.weight = weight;
        this.isAccessible = isAccessible;
        this.instruction = instruction;
        this.bidirectional = bidirectional;
    }

    public UUID getId() { return id; }
    public UUID getBuildingId() { return buildingId; }
    public UUID getFromNodeId() { return fromNodeId; }
    public UUID getToNodeId() { return toNodeId; }
    public BigDecimal getWeight() { return weight; }
    public boolean isAccessible() { return isAccessible; }
    public String getInstruction() { return instruction; }
    public boolean isBidirectional() { return bidirectional; }
}
