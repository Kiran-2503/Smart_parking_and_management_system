package com.smartpark.dto;

/**
 * Request DTO for creating or updating a parking floor.
 */
public final class FloorRequestDto {

    private final Integer floorNumber;
    private final String name;
    private final String layoutReference;
    private final String layoutMetadataJson;

    public FloorRequestDto(Integer floorNumber, String name, String layoutReference, String layoutMetadataJson) {
        this.floorNumber = floorNumber;
        this.name = name;
        this.layoutReference = layoutReference;
        this.layoutMetadataJson = layoutMetadataJson;
    }

    public Integer getFloorNumber() { return floorNumber; }
    public String getName() { return name; }
    public String getLayoutReference() { return layoutReference; }
    public String getLayoutMetadataJson() { return layoutMetadataJson; }
}
