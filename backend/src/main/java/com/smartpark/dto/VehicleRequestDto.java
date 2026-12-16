package com.smartpark.dto;

/**
 * Request DTO for creating or updating a customer vehicle.
 */
public final class VehicleRequestDto {

    private final String registrationNumber;
    private final String vehicleType;
    private final String make;
    private final String model;
    private final String color;
    private final boolean isEv;
    private final boolean isDefault;

    public VehicleRequestDto(String registrationNumber, String vehicleType,
                             String make, String model, String color,
                             boolean isEv, boolean isDefault) {
        this.registrationNumber = registrationNumber;
        this.vehicleType = vehicleType;
        this.make = make;
        this.model = model;
        this.color = color;
        this.isEv = isEv;
        this.isDefault = isDefault;
    }

    public String getRegistrationNumber() { return registrationNumber; }
    public String getVehicleType() { return vehicleType; }
    public String getMake() { return make; }
    public String getModel() { return model; }
    public String getColor() { return color; }
    public boolean isEv() { return isEv; }
    public boolean isDefault() { return isDefault; }
}
