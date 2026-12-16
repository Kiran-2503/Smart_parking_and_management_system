package com.smartpark.dto;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * Immutable detail DTO for a single approved parking facility, including buildings and floors.
 */
public final class FacilityDetailDto {

    public static final class FloorSummary {
        private final UUID id;
        private final int floorNumber;
        private final String name;
        private final String layoutReference;

        public FloorSummary(UUID id, int floorNumber, String name, String layoutReference) {
            this.id = id;
            this.floorNumber = floorNumber;
            this.name = name;
            this.layoutReference = layoutReference;
        }

        public UUID getId() { return id; }
        public int getFloorNumber() { return floorNumber; }
        public String getName() { return name; }
        public String getLayoutReference() { return layoutReference; }
    }

    public static final class BuildingSummary {
        private final UUID id;
        private final String name;
        private final String assetReference;
        private final String templateKey;
        private final List<FloorSummary> floors;

        public BuildingSummary(UUID id, String name, String assetReference,
                               String templateKey, List<FloorSummary> floors) {
            this.id = id;
            this.name = name;
            this.assetReference = assetReference;
            this.templateKey = templateKey;
            this.floors = Collections.unmodifiableList(floors);
        }

        public UUID getId() { return id; }
        public String getName() { return name; }
        public String getAssetReference() { return assetReference; }
        public String getTemplateKey() { return templateKey; }
        public List<FloorSummary> getFloors() { return floors; }
    }

    private final UUID id;
    private final String name;
    private final String description;
    private final String address;
    private final String locality;
    private final BigDecimal latitude;
    private final BigDecimal longitude;
    private final String operatingHoursJson;
    private final boolean is24Hours;
    private final int totalSlots;
    private final int availableSlots;
    private final int evSlots;
    private final int accessibleSlots;
    private final List<BuildingSummary> buildings;

    public FacilityDetailDto(UUID id, String name, String description, String address,
                             String locality, BigDecimal latitude, BigDecimal longitude,
                             String operatingHoursJson, boolean is24Hours,
                             int totalSlots, int availableSlots, int evSlots,
                             int accessibleSlots, List<BuildingSummary> buildings) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.address = address;
        this.locality = locality;
        this.latitude = latitude;
        this.longitude = longitude;
        this.operatingHoursJson = operatingHoursJson;
        this.is24Hours = is24Hours;
        this.totalSlots = totalSlots;
        this.availableSlots = availableSlots;
        this.evSlots = evSlots;
        this.accessibleSlots = accessibleSlots;
        this.buildings = Collections.unmodifiableList(buildings);
    }

    public UUID getId() { return id; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public String getAddress() { return address; }
    public String getLocality() { return locality; }
    public BigDecimal getLatitude() { return latitude; }
    public BigDecimal getLongitude() { return longitude; }
    public String getOperatingHoursJson() { return operatingHoursJson; }
    public boolean is24Hours() { return is24Hours; }
    public int getTotalSlots() { return totalSlots; }
    public int getAvailableSlots() { return availableSlots; }
    public int getEvSlots() { return evSlots; }
    public int getAccessibleSlots() { return accessibleSlots; }
    public List<BuildingSummary> getBuildings() { return buildings; }
}
