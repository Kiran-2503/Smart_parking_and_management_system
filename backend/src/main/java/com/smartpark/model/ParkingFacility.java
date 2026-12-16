package com.smartpark.model;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Domain entity representing a row in public.parking_facilities.
 */
public class ParkingFacility extends BaseEntity {

    private UUID ownerId;
    private String name;
    private String description;
    private String address;
    private String locality;
    private BigDecimal latitude;
    private BigDecimal longitude;
    private String approvalStatus;
    private String operatingHoursJson;
    private boolean is24Hours;

    public ParkingFacility() {
    }

    public ParkingFacility(UUID id, UUID ownerId, String name, String description,
                           String address, String locality, BigDecimal latitude, BigDecimal longitude,
                           String approvalStatus, String operatingHoursJson, boolean is24Hours,
                           OffsetDateTime createdAt, OffsetDateTime updatedAt) {
        super(id, createdAt, updatedAt);
        this.ownerId = ownerId;
        this.name = name;
        this.description = description;
        this.address = address;
        this.locality = locality;
        this.latitude = latitude;
        this.longitude = longitude;
        this.approvalStatus = approvalStatus;
        this.operatingHoursJson = operatingHoursJson;
        this.is24Hours = is24Hours;
    }

    public UUID getOwnerId() {
        return ownerId;
    }

    public void setOwnerId(UUID ownerId) {
        this.ownerId = ownerId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public String getLocality() {
        return locality;
    }

    public void setLocality(String locality) {
        this.locality = locality;
    }

    public BigDecimal getLatitude() {
        return latitude;
    }

    public void setLatitude(BigDecimal latitude) {
        this.latitude = latitude;
    }

    public BigDecimal getLongitude() {
        return longitude;
    }

    public void setLongitude(BigDecimal longitude) {
        this.longitude = longitude;
    }

    public String getApprovalStatus() {
        return approvalStatus;
    }

    public void setApprovalStatus(String approvalStatus) {
        this.approvalStatus = approvalStatus;
    }

    public String getOperatingHoursJson() {
        return operatingHoursJson;
    }

    public void setOperatingHoursJson(String operatingHoursJson) {
        this.operatingHoursJson = operatingHoursJson;
    }

    public boolean is24Hours() {
        return is24Hours;
    }

    public void set24Hours(boolean is24Hours) {
        this.is24Hours = is24Hours;
    }
}
