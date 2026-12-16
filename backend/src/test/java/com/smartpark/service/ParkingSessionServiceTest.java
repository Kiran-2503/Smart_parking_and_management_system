package com.smartpark.service;

import com.smartpark.dto.ParkingSessionDto;
import com.smartpark.model.Profile;
import com.smartpark.model.UserRole;
import com.smartpark.repository.ParkingSessionRepository;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ParkingSessionServiceTest {

    private static final UUID OWNER_A = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID OWNER_B = UUID.fromString("22222222-2222-2222-2222-222222222222");
    private static final UUID CUST_A = UUID.fromString("33333333-3333-3333-3333-333333333333");

    private static Profile ownerA() {
        return new Profile(OWNER_A, UserRole.OWNER, "Owner A", null, null, OffsetDateTime.now(), OffsetDateTime.now());
    }

    private static Profile ownerB() {
        return new Profile(OWNER_B, UserRole.OWNER, "Owner B", null, null, OffsetDateTime.now(), OffsetDateTime.now());
    }

    private static Profile customerA() {
        return new Profile(CUST_A, UserRole.CUSTOMER, "Cust A", null, null, OffsetDateTime.now(), OffsetDateTime.now());
    }

    @Test
    void normalizesQrPayloadAndProcessesEntryThenExit() throws SQLException {
        InMemorySessionRepo repo = new InMemorySessionRepo();
        ParkingSessionService service = new ParkingSessionService(repo);

        assertEquals("PASS-1234", ParkingSessionService.normalizeCode("PASS-1234|SP-1234"));

        ParkingSessionDto entry = service.recordEntry(ownerA(), "PASS-1234|SP-1234");
        assertEquals("ACTIVE", entry.getStatus());

        // Duplicate entry blocked
        assertThrows(IllegalStateException.class, () -> service.recordEntry(ownerA(), "PASS-1234"));

        ParkingSessionDto exit = service.recordExit(ownerA(), "SP-1234");
        assertEquals("COMPLETED", exit.getStatus());

        // Duplicate exit blocked
        assertThrows(IllegalStateException.class, () -> service.recordExit(ownerA(), "SP-1234"));
    }

    @Test
    void blocksUnauthorizedCustomerAndCrossOwnerOperator() {
        InMemorySessionRepo repo = new InMemorySessionRepo();
        ParkingSessionService service = new ParkingSessionService(repo);

        assertThrows(SecurityException.class, () -> service.lookup(customerA(), "PASS-1234"));
        assertThrows(SecurityException.class, () -> service.recordEntry(ownerB(), "PASS-1234"));
        assertThrows(SecurityException.class, () -> service.recordExit(ownerB(), "PASS-1234"));
        assertThrows(NoSuchElementException.class, () -> service.lookup(ownerA(), "UNKNOWN"));
        assertThrows(IllegalArgumentException.class, () -> service.lookup(ownerA(), "  "));
    }

    private static final class InMemorySessionRepo extends ParkingSessionRepository {
        private String sessionStatus = null;

        InMemorySessionRepo() {
            super(null);
        }

        @Override
        public Optional<ParkingSessionDto> lookupByCode(String code) {
            if (!"PASS-1234".equals(code) && !"SP-1234".equals(code)) {
                return Optional.empty();
            }
            return Optional.of(new ParkingSessionDto(
                    sessionStatus != null ? UUID.randomUUID() : null,
                    UUID.randomUUID(), "SP-1234", UUID.randomUUID(), "Central Hub",
                    UUID.randomUUID(), "A-01", "KA01AB1234",
                    OffsetDateTime.now(), "COMPLETED".equals(sessionStatus) ? OffsetDateTime.now() : null,
                    sessionStatus, "CONFIRMED", "PASS-1234"
            ));
        }

        @Override
        public ParkingSessionDto processEntry(String code, UUID operatorId, boolean isAdmin) {
            if (!isAdmin && !OWNER_A.equals(operatorId)) {
                throw new SecurityException("Unauthorized operator.");
            }
            if (sessionStatus != null) {
                throw new IllegalStateException("Duplicate entry.");
            }
            sessionStatus = "ACTIVE";
            return lookupByCode(code).orElseThrow();
        }

        @Override
        public ParkingSessionDto processExit(String code, UUID operatorId, boolean isAdmin) {
            if (!isAdmin && !OWNER_A.equals(operatorId)) {
                throw new SecurityException("Unauthorized operator.");
            }
            if (!"ACTIVE".equals(sessionStatus)) {
                throw new IllegalStateException("No active session.");
            }
            sessionStatus = "COMPLETED";
            return lookupByCode(code).orElseThrow();
        }

        @Override
        public List<ParkingSessionDto> findRecentByOwnerId(UUID ownerId) {
            return List.of();
        }
    }
}
