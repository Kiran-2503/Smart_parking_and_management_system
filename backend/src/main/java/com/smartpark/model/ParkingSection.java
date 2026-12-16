package com.smartpark.model;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Domain entity representing a row in public.parking_sections.
 */
public class ParkingSection extends BaseEntity {

    private UUID floorId;
    private String name;
    private String layoutInfoJson;
    private int displayOrder;

    public ParkingSection() {
    }

    public ParkingSection(UUID id, UUID floorId, String name, String layoutInfoJson,
                          int displayOrder, OffsetDateTime createdAt, OffsetDateTime updatedAt) {
        super(id, createdAt, updatedAt);
        this.floorId = floorId;
        this.name = name;
        this.layoutInfoJson = layoutInfoJson;
        this.displayOrder = displayOrder;
    }

    public UUID getFloorId() { return floorId; }
    public void setFloorId(UUID floorId) { this.floorId = floorId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getLayoutInfoJson() { return layoutInfoJson; }
    public void setLayoutInfoJson(String layoutInfoJson) { this.layoutInfoJson = layoutInfoJson; }
    public int getDisplayOrder() { return displayOrder; }
    public void setDisplayOrder(int displayOrder) { this.displayOrder = displayOrder; }
}
