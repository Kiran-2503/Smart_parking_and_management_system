package com.smartpark.service;

import com.smartpark.dto.ReservationDto;
import com.smartpark.dto.ReservationRequestDto;
import com.smartpark.model.Profile;
import com.smartpark.model.UserRole;
import com.smartpark.repository.ReservationRepository;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReservationServiceTest {

    private static final UUID CUST_A = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID CUST_B = UUID.fromString("22222222-2222-2222-2222-222222222222");
    private static final UUID OWNER_A = UUID.fromString("33333333-3333-3333-3333-333333333333");
    private static final UUID SLOT_ID = UUID.fromString("55555555-5555-5555-5555-555555555555");
    private static final UUID VEH_ID = UUID.fromString("66666666-6666-6666-6666-666666666666");

    private static Profile customerA() {
        return new Profile(CUST_A, UserRole.CUSTOMER, "Cust A", null, null, OffsetDateTime.now(), OffsetDateTime.now());
    }

    private static Profile customerB() {
        return new Profile(CUST_B, UserRole.CUSTOMER, "Cust B", null, null, OffsetDateTime.now(), OffsetDateTime.now());
    }

    private static Profile ownerA() {
        return new Profile(OWNER_A, UserRole.OWNER, "Owner A", null, null, OffsetDateTime.now(), OffsetDateTime.now());
    }

    @Test
    void createsCancelsAndPreventsOverlap() throws SQLException {
        InMemoryReservationRepo repo = new InMemoryReservationRepo();
        ReservationService service = new ReservationService(repo);

        OffsetDateTime start = OffsetDateTime.now().plusHours(1);
        OffsetDateTime end = start.plusHours(2);

        ReservationDto created = service.createReservation(customerA(),
                new ReservationRequestDto(SLOT_ID, VEH_ID, start, end, "Near elevator"));
        assertEquals("CONFIRMED", created.getStatus());
        assertTrue(created.getBookingReference().startsWith("SP-"));

        // Overlapping booking rejected
        assertThrows(IllegalStateException.class, () -> service.createReservation(customerB(),
                new ReservationRequestDto(SLOT_ID, VEH_ID, start.plusMinutes(30), end.plusMinutes(30), null)));

        // Cross-customer view/cancel denied
        assertThrows(SecurityException.class, () -> service.getReservation(customerB(), created.getId()));
        assertThrows(SecurityException.class, () -> service.cancelReservation(customerB(), created.getId()));

        // Customer cancels
        ReservationDto cancelled = service.cancelReservation(customerA(), created.getId());
        assertEquals("CANCELLED", cancelled.getStatus());

        // Cannot cancel twice
        assertThrows(IllegalStateException.class, () -> service.cancelReservation(customerA(), created.getId()));
    }

    @Test
    void validatesDatesAndDurations() {
        ReservationService service = new ReservationService(new InMemoryReservationRepo());
        OffsetDateTime now = OffsetDateTime.now();

        // Past start time
        assertThrows(IllegalArgumentException.class, () -> service.createReservation(customerA(),
                new ReservationRequestDto(SLOT_ID, VEH_ID, now.minusHours(1), now.plusHours(1), null)));

        // End before start
        assertThrows(IllegalArgumentException.class, () -> service.createReservation(customerA(),
                new ReservationRequestDto(SLOT_ID, VEH_ID, now.plusHours(2), now.plusHours(1), null)));

        // Too short (< 15 min)
        assertThrows(IllegalArgumentException.class, () -> service.createReservation(customerA(),
                new ReservationRequestDto(SLOT_ID, VEH_ID, now.plusHours(1), now.plusHours(1).plusMinutes(10), null)));

        // Too long (> 24h)
        assertThrows(IllegalArgumentException.class, () -> service.createReservation(customerA(),
                new ReservationRequestDto(SLOT_ID, VEH_ID, now.plusHours(1), now.plusHours(26), null)));
    }

    @Test
    void ownerReservationsRestrictedToOwnerOrAdmin() throws SQLException {
        InMemoryReservationRepo repo = new InMemoryReservationRepo();
        ReservationService service = new ReservationService(repo);

        assertThrows(SecurityException.class, () -> service.listOwnerReservations(customerA()));
        assertEquals(0, service.listOwnerReservations(ownerA()).size());
    }

    private static final class InMemoryReservationRepo extends ReservationRepository {
        private final Map<UUID, ReservationDto> store = new LinkedHashMap<>();

        InMemoryReservationRepo() {
            super(null);
        }

        @Override
        public ReservationDto createReservation(UUID customerId, ReservationRequestDto req, String bookingRef) {
            boolean overlap = store.values().stream().anyMatch(r ->
                    r.getSlotId().equals(req.getSlotId())
                            && ("CONFIRMED".equals(r.getStatus()) || "PENDING".equals(r.getStatus()))
                            && r.getStartTime().isBefore(req.getEndTime())
                            && req.getStartTime().isBefore(r.getEndTime())
            );
            if (overlap) {
                throw new IllegalStateException("Slot is already reserved for the selected time window.");
            }
            UUID id = UUID.randomUUID();
            ReservationDto dto = new ReservationDto(
                    id, customerId, UUID.randomUUID(), "Central Hub",
                    req.getSlotId(), "A-01", "Level 1",
                    req.getVehicleId(), "KA01AB1234", "CAR",
                    req.getStartTime(), req.getEndTime(),
                    "CONFIRMED", bookingRef, req.getNotes(), OffsetDateTime.now()
            );
            store.put(id, dto);
            return dto;
        }

        @Override
        public Optional<ReservationDto> findById(UUID reservationId) {
            return Optional.ofNullable(store.get(reservationId));
        }

        @Override
        public List<ReservationDto> findByCustomerId(UUID customerId) {
            List<ReservationDto> res = new ArrayList<>();
            store.values().stream().filter(r -> r.getCustomerId().equals(customerId)).forEach(res::add);
            return res;
        }

        @Override
        public List<ReservationDto> findByOwnerId(UUID ownerId) {
            return List.of();
        }

        @Override
        public ReservationDto cancelReservation(UUID reservationId) {
            ReservationDto old = store.get(reservationId);
            ReservationDto updated = new ReservationDto(
                    old.getId(), old.getCustomerId(), old.getFacilityId(), old.getFacilityName(),
                    old.getSlotId(), old.getSlotNumber(), old.getFloorName(),
                    old.getVehicleId(), old.getVehicleRegistration(), old.getVehicleType(),
                    old.getStartTime(), old.getEndTime(),
                    "CANCELLED", old.getBookingReference(), old.getNotes(), old.getCreatedAt()
            );
            store.put(reservationId, updated);
            return updated;
        }
    }
}
