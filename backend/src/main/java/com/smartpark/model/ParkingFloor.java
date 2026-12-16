package com.smartpark.model;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Domain entity representing a row in public.parking_floors.
 */
public class ParkingFloor extends BaseEntity {

    private UUID buildingId;
    private int floorNumber;
    private String name;
    private String layoutReference;
    private String layoutMetadataJson;

    public ParkingFloor() {
    }

    public ParkingFloor(UUID id, UUID buildingId, int floorNumber, String name,
                        String layoutReference, String layoutMetadataJson,
                        OffsetDateTime createdAt, OffsetDateTime updatedAt) {
        super(id, createdAt, updatedAt);
        this.buildingId = buildingId;
        this.floorNumber = floorNumber;
        this.name = name;
        this.layoutReference = layoutReference;
        this.layoutMetadataJson = layoutMetadataJson;
    }

    public UUID getBuildingId() { return buildingId; }
    public void setBuildingId(UUID buildingId) { this.buildingId = buildingId; }
    public int getFloorNumber() { return floorNumber; }
    public void setFloorNumber(int floorNumber) { this.floorNumber = floorNumber; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getLayoutReference() { return layoutReference; }
    public void setLayoutReference(String layoutReference) { this.layoutReference = layoutReference; }
    public String getLayoutMetadataJson() { return layoutMetadataJson; }
    public void setLayoutMetadataJson(String layoutMetadataJson) { this.layoutMetadataJson = layoutMetadataJson; }
}
