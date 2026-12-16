package com.smartpark.dto;

import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * Immutable DTO representing a floor's 3D layout, sections, and slots.
 */
public final class FloorLayoutDto {

    public static final class SectionLayout {
        private final UUID id;
        private final String name;
        private final String layoutInfoJson;
        private final int displayOrder;
        private final List<SlotDto> slots;

        public SectionLayout(UUID id, String name, String layoutInfoJson,
                             int displayOrder, List<SlotDto> slots) {
            this.id = id;
            this.name = name;
            this.layoutInfoJson = layoutInfoJson;
            this.displayOrder = displayOrder;
            this.slots = Collections.unmodifiableList(slots);
        }

        public UUID getId() { return id; }
        public String getName() { return name; }
        public String getLayoutInfoJson() { return layoutInfoJson; }
        public int getDisplayOrder() { return displayOrder; }
        public List<SlotDto> getSlots() { return slots; }
    }

    private final UUID facilityId;
    private final String facilityName;
    private final UUID buildingId;
    private final String buildingName;
    private final UUID floorId;
    private final int floorNumber;
    private final String floorName;
    private final String layoutReference;
    private final String layoutMetadataJson;
    private final List<SectionLayout> sections;

    public FloorLayoutDto(UUID facilityId, String facilityName, UUID buildingId, String buildingName,
                          UUID floorId, int floorNumber, String floorName,
                          String layoutReference, String layoutMetadataJson,
                          List<SectionLayout> sections) {
        this.facilityId = facilityId;
        this.facilityName = facilityName;
        this.buildingId = buildingId;
        this.buildingName = buildingName;
        this.floorId = floorId;
        this.floorNumber = floorNumber;
        this.floorName = floorName;
        this.layoutReference = layoutReference;
        this.layoutMetadataJson = layoutMetadataJson;
        this.sections = Collections.unmodifiableList(sections);
    }

    public UUID getFacilityId() { return facilityId; }
    public String getFacilityName() { return facilityName; }
    public UUID getBuildingId() { return buildingId; }
    public String getBuildingName() { return buildingName; }
    public UUID getFloorId() { return floorId; }
    public int getFloorNumber() { return floorNumber; }
    public String getFloorName() { return floorName; }
    public String getLayoutReference() { return layoutReference; }
    public String getLayoutMetadataJson() { return layoutMetadataJson; }
    public List<SectionLayout> getSections() { return sections; }
}
