package com.smartpark.service;

import com.smartpark.dto.VehicleRequestDto;
import com.smartpark.model.Profile;
import com.smartpark.model.UserRole;
import com.smartpark.model.Vehicle;
import com.smartpark.repository.VehicleRepository;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VehicleServiceTest {

    private static final UUID CUST_A = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID CUST_B = UUID.fromString("22222222-2222-2222-2222-222222222222");

    private static Profile customerA() {
        return new Profile(CUST_A, UserRole.CUSTOMER, "Cust A", null, null, OffsetDateTime.now(), OffsetDateTime.now());
    }

    private static Profile customerB() {
        return new Profile(CUST_B, UserRole.CUSTOMER, "Cust B", null, null, OffsetDateTime.now(), OffsetDateTime.now());
    }

    @Test
    void createUpdateDefaultAndDeleteVehicle() throws SQLException {
        InMemoryVehicleRepo repo = new InMemoryVehicleRepo();
        VehicleService service = new VehicleService(repo);

        Vehicle v1 = service.createVehicle(customerA(),
                new VehicleRequestDto("ka01ab1234", "car", "Tata", "Nexon", "White", false, true));
        assertEquals("KA01AB1234", v1.getRegistrationNumber());
        assertEquals("CAR", v1.getVehicleType());
        assertTrue(v1.isDefault());

        Vehicle v2 = service.createVehicle(customerA(),
                new VehicleRequestDto("ka02xy9999", "ev", "MG", "ZS EV", "Blue", false, false));
        assertTrue(v2.isEv());
        assertFalse(v2.isDefault());

        Vehicle v2Default = service.setDefaultVehicle(customerA(), v2.getId());
        assertTrue(v2Default.isDefault());
        assertFalse(service.getVehicle(customerA(), v1.getId()).isDefault());

        Vehicle updated = service.updateVehicle(customerA(), v1.getId(),
                new VehicleRequestDto("KA01AB1234", "SUV", "Tata", "Harrier", "Black", false, false));
        assertEquals("SUV", updated.getVehicleType());

        service.deleteVehicle(customerA(), v1.getId());
        assertThrows(NoSuchElementException.class, () -> service.getVehicle(customerA(), v1.getId()));
    }

    @Test
    void customerIsolationBlocksCrossCustomerAccess() throws SQLException {
        InMemoryVehicleRepo repo = new InMemoryVehicleRepo();
        VehicleService service = new VehicleService(repo);
        Vehicle v = service.createVehicle(customerA(),
                new VehicleRequestDto("KA01AB1234", "CAR", null, null, null, false, false));

        assertThrows(SecurityException.class, () -> service.getVehicle(customerB(), v.getId()));
        assertThrows(SecurityException.class, () -> service.updateVehicle(customerB(), v.getId(),
                new VehicleRequestDto("KA01AB1234", "CAR", null, null, null, false, false)));
        assertThrows(SecurityException.class, () -> service.setDefaultVehicle(customerB(), v.getId()));
        assertThrows(SecurityException.class, () -> service.deleteVehicle(customerB(), v.getId()));
    }

    @Test
    void rejectsInvalidRegistrationAndVehicleType() {
        VehicleService service = new VehicleService(new InMemoryVehicleRepo());

        assertThrows(IllegalArgumentException.class, () -> service.createVehicle(customerA(),
                new VehicleRequestDto("A", "CAR", null, null, null, false, false)));
        assertThrows(IllegalArgumentException.class, () -> service.createVehicle(customerA(),
                new VehicleRequestDto("KA01AB1234", "SPACESHIP", null, null, null, false, false)));
        assertThrows(SecurityException.class, () -> service.listVehicles(null));
    }

    private static final class InMemoryVehicleRepo extends VehicleRepository {
        private final Map<UUID, Vehicle> store = new LinkedHashMap<>();

        InMemoryVehicleRepo() {
            super(null);
        }

        @Override
        public List<Vehicle> findAllByCustomerId(UUID customerId) {
            List<Vehicle> res = new ArrayList<>();
            store.values().stream().filter(v -> v.getCustomerId().equals(customerId)).forEach(res::add);
            return res;
        }

        @Override
        public Optional<Vehicle> findById(UUID vehicleId) {
            return Optional.ofNullable(store.get(vehicleId));
        }

        @Override
        public Vehicle createVehicle(UUID customerId, VehicleRequestDto req) {
            if (req.isDefault()) {
                clearDefaults(customerId);
            }
            UUID id = UUID.randomUUID();
            Vehicle v = new Vehicle(id, customerId, req.getRegistrationNumber(), req.getVehicleType(),
                    req.getMake(), req.getModel(), req.getColor(), req.isEv(), req.isDefault(),
                    OffsetDateTime.now(), OffsetDateTime.now());
            store.put(id, v);
            return v;
        }

        @Override
        public Vehicle updateVehicle(UUID vehicleId, UUID customerId, VehicleRequestDto req) {
            if (req.isDefault()) {
                clearDefaults(customerId);
            }
            Vehicle old = store.get(vehicleId);
            Vehicle v = new Vehicle(vehicleId, customerId, req.getRegistrationNumber(), req.getVehicleType(),
                    req.getMake(), req.getModel(), req.getColor(), req.isEv(), req.isDefault(),
                    old.getCreatedAt(), OffsetDateTime.now());
            store.put(vehicleId, v);
            return v;
        }

        @Override
        public Vehicle setDefaultVehicle(UUID vehicleId, UUID customerId) {
            clearDefaults(customerId);
            Vehicle old = store.get(vehicleId);
            Vehicle v = new Vehicle(vehicleId, customerId, old.getRegistrationNumber(), old.getVehicleType(),
                    old.getMake(), old.getModel(), old.getColor(), old.isEv(), true,
                    old.getCreatedAt(), OffsetDateTime.now());
            store.put(vehicleId, v);
            return v;
        }

        @Override
        public boolean deleteVehicle(UUID vehicleId) {
            return store.remove(vehicleId) != null;
        }

        private void clearDefaults(UUID customerId) {
            store.values().stream()
                    .filter(v -> v.getCustomerId().equals(customerId) && v.isDefault())
                    .forEach(v -> v.setDefault(false));
        }
    }
}
