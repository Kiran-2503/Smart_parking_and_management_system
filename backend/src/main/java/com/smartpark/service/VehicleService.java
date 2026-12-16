package com.smartpark.service;

import com.smartpark.dto.VehicleRequestDto;
import com.smartpark.model.Profile;
import com.smartpark.model.UserRole;
import com.smartpark.model.Vehicle;
import com.smartpark.repository.VehicleRepository;

import java.sql.SQLException;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Set;
import java.util.UUID;

/**
 * Business service for customer-scoped vehicle management.
 */
public class VehicleService {

    private static final Set<String> VALID_VEHICLE_TYPES = Set.of(
            "CAR", "TWO_WHEELER", "SUV", "EV", "VAN", "TRUCK"
    );

    private final VehicleRepository repository;

    public VehicleService() {
        this(new VehicleRepository());
    }

    public VehicleService(VehicleRepository repository) {
        this.repository = repository;
    }

    public List<Vehicle> listVehicles(Profile actor) throws SQLException {
        requireAuthenticated(actor);
        return repository.findAllByCustomerId(actor.getId());
    }

    public Vehicle getVehicle(Profile actor, UUID vehicleId) throws SQLException {
        requireAuthenticated(actor);
        if (vehicleId == null) {
            throw new IllegalArgumentException("Vehicle ID is required.");
        }
        Vehicle v = repository.findById(vehicleId)
                .orElseThrow(() -> new NoSuchElementException("Vehicle not found."));
        requireOwnership(actor, v);
        return v;
    }

    public Vehicle createVehicle(Profile actor, VehicleRequestDto req) throws SQLException {
        requireAuthenticated(actor);
        VehicleRequestDto normalized = validateAndNormalize(req);
        return repository.createVehicle(actor.getId(), normalized);
    }

    public Vehicle updateVehicle(Profile actor, UUID vehicleId, VehicleRequestDto req) throws SQLException {
        Vehicle existing = getVehicle(actor, vehicleId);
        VehicleRequestDto normalized = validateAndNormalize(req);
        return repository.updateVehicle(vehicleId, existing.getCustomerId(), normalized);
    }

    public Vehicle setDefaultVehicle(Profile actor, UUID vehicleId) throws SQLException {
        Vehicle existing = getVehicle(actor, vehicleId);
        return repository.setDefaultVehicle(vehicleId, existing.getCustomerId());
    }

    public void deleteVehicle(Profile actor, UUID vehicleId) throws SQLException {
        getVehicle(actor, vehicleId);
        repository.deleteVehicle(vehicleId);
    }

    private static void requireAuthenticated(Profile actor) {
        if (actor == null) {
            throw new SecurityException("Authentication required.");
        }
    }

    private static void requireOwnership(Profile actor, Vehicle vehicle) {
        if (actor.getRole() == UserRole.ADMIN) {
            return;
        }
        if (!actor.getId().equals(vehicle.getCustomerId())) {
            throw new SecurityException("You do not have permission to access this vehicle.");
        }
    }

    private static VehicleRequestDto validateAndNormalize(VehicleRequestDto req) {
        if (req == null) {
            throw new IllegalArgumentException("Vehicle payload is required.");
        }
        String reg = req.getRegistrationNumber() == null
                ? ""
                : req.getRegistrationNumber().trim().toUpperCase();
        if (reg.length() < 2) {
            throw new IllegalArgumentException("Registration number must be at least 2 characters.");
        }

        String type = req.getVehicleType() == null ? "" : req.getVehicleType().trim().toUpperCase();
        if (!VALID_VEHICLE_TYPES.contains(type)) {
            throw new IllegalArgumentException("Unsupported vehicle type: " + type);
        }

        return new VehicleRequestDto(
                reg,
                type,
                trimOrNull(req.getMake()),
                trimOrNull(req.getModel()),
                trimOrNull(req.getColor()),
                req.isEv() || "EV".equals(type),
                req.isDefault()
        );
    }

    private static String trimOrNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
