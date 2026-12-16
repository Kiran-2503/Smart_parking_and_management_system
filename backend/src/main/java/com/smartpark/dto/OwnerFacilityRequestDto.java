package com.smartpark.dto;

import java.math.BigDecimal;

/**
 * Request DTO for creating or updating a parking facility as an owner.
 * Note: ownerId and approvalStatus are intentionally excluded so clients cannot supply them.
 */
public final class OwnerFacilityRequestDto {

    private final String name;
    private final String description;
    private final String address;
    private final String locality;
    private final BigDecimal latitude;
    private final BigDecimal longitude;
    private final String operatingHoursJson;
    private final boolean is24Hours;

    public OwnerFacilityRequestDto(String name, String description, String address,
                                   String locality, BigDecimal latitude, BigDecimal longitude,
                                   String operatingHoursJson, boolean is24Hours) {
        this.name = name;
        this.description = description;
        this.address = address;
        this.locality = locality;
        this.latitude = latitude;
        this.longitude = longitude;
        this.operatingHoursJson = operatingHoursJson;
        this.is24Hours = is24Hours;
    }

    public String getName() { return name; }
    public String getDescription() { return description; }
    public String getAddress() { return address; }
    public String getLocality() { return locality; }
    public BigDecimal getLatitude() { return latitude; }
    public BigDecimal getLongitude() { return longitude; }
    public String getOperatingHoursJson() { return operatingHoursJson; }
    public boolean is24Hours() { return is24Hours; }
}
