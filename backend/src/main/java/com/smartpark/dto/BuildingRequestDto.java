package com.smartpark.dto;

/**
 * Request DTO for creating or updating a parking building.
 */
public final class BuildingRequestDto {

    private final String name;
    private final String assetReference;
    private final String templateKey;
    private final int assetVersion;

    public BuildingRequestDto(String name, String assetReference, String templateKey, int assetVersion) {
        this.name = name;
        this.assetReference = assetReference;
        this.templateKey = templateKey;
        this.assetVersion = assetVersion;
    }

    public String getName() { return name; }
    public String getAssetReference() { return assetReference; }
    public String getTemplateKey() { return templateKey; }
    public int getAssetVersion() { return assetVersion; }
}
