package com.smartpark.model;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Domain entity representing a row in public.parking_buildings.
 */
public class ParkingBuilding extends BaseEntity {

    private UUID facilityId;
    private String name;
    private String assetReference;
    private String templateKey;
    private int assetVersion;

    public ParkingBuilding() {
    }

    public ParkingBuilding(UUID id, UUID facilityId, String name, String assetReference,
                           String templateKey, int assetVersion,
                           OffsetDateTime createdAt, OffsetDateTime updatedAt) {
        super(id, createdAt, updatedAt);
        this.facilityId = facilityId;
        this.name = name;
        this.assetReference = assetReference;
        this.templateKey = templateKey;
        this.assetVersion = assetVersion;
    }

    public UUID getFacilityId() { return facilityId; }
    public void setFacilityId(UUID facilityId) { this.facilityId = facilityId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getAssetReference() { return assetReference; }
    public void setAssetReference(String assetReference) { this.assetReference = assetReference; }
    public String getTemplateKey() { return templateKey; }
    public void setTemplateKey(String templateKey) { this.templateKey = templateKey; }
    public int getAssetVersion() { return assetVersion; }
    public void setAssetVersion(int assetVersion) { this.assetVersion = assetVersion; }
}
