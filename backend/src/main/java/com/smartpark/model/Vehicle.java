package com.smartpark.model;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Domain entity representing a row in public.vehicles.
 */
public class Vehicle extends BaseEntity {

    private UUID customerId;
    private String registrationNumber;
    private String vehicleType;
    private String make;
    private String model;
    private String color;
    private boolean isEv;
    private boolean isDefault;

    public Vehicle() {
    }

    public Vehicle(UUID id, UUID customerId, String registrationNumber, String vehicleType,
                   String make, String model, String color, boolean isEv, boolean isDefault,
                   OffsetDateTime createdAt, OffsetDateTime updatedAt) {
        super(id, createdAt, updatedAt);
        this.customerId = customerId;
        this.registrationNumber = registrationNumber;
        this.vehicleType = vehicleType;
        this.make = make;
        this.model = model;
        this.color = color;
        this.isEv = isEv;
        this.isDefault = isDefault;
    }

    public UUID getCustomerId() { return customerId; }
    public void setCustomerId(UUID customerId) { this.customerId = customerId; }
    public String getRegistrationNumber() { return registrationNumber; }
    public void setRegistrationNumber(String registrationNumber) { this.registrationNumber = registrationNumber; }
    public String getVehicleType() { return vehicleType; }
    public void setVehicleType(String vehicleType) { this.vehicleType = vehicleType; }
    public String getMake() { return make; }
    public void setMake(String make) { this.make = make; }
    public String getModel() { return model; }
    public void setModel(String model) { this.model = model; }
    public String getColor() { return color; }
    public void setColor(String color) { this.color = color; }
    public boolean isEv() { return isEv; }
    public void setEv(boolean ev) { isEv = ev; }
    public boolean isDefault() { return isDefault; }
    public void setDefault(boolean aDefault) { isDefault = aDefault; }
}
