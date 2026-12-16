package com.smartpark.service;

import com.smartpark.dto.FloorLayoutDto;
import com.smartpark.dto.SlotDto;
import com.smartpark.repository.ParkingLayoutRepository;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ParkingLayoutServiceTest {

    @Test
    void rejectsNullFloorId() {
        ParkingLayoutService service = new ParkingLayoutService(new StubLayoutRepository(null));
        assertThrows(IllegalArgumentException.class, () -> service.getFloorLayout(null));
    }

    @Test
    void returnsEmptyWhenFloorNotFoundOrUnapproved() throws SQLException {
        ParkingLayoutService service = new ParkingLayoutService(new StubLayoutRepository(null));
        Optional<FloorLayoutDto> result = service.getFloorLayout(UUID.randomUUID());
        assertTrue(result.isEmpty());
    }

    @Test
    void returnsLayoutWithSlotsWhenPresent() throws SQLException {
        UUID floorId = UUID.randomUUID();
        UUID sectionId = UUID.randomUUID();
        SlotDto slot = new SlotDto(
                UUID.randomUUID(), sectionId, "A-01", "EV",
                List.of("CAR", "EV"), "AVAILABLE",
                new BigDecimal("1.500"), new BigDecimal("0.000"), new BigDecimal("2.000"),
                new BigDecimal("0.000"), new BigDecimal("2.50"), new BigDecimal("5.00")
        );
        FloorLayoutDto dto = new FloorLayoutDto(
                UUID.randomUUID(), "Central Hub",
                UUID.randomUUID(), "Main Tower",
                floorId, 1, "Level 1",
                "models/floor1.glb", "{}",
                List.of(new FloorLayoutDto.SectionLayout(sectionId, "Zone A", "{}", 1, List.of(slot)))
        );

        ParkingLayoutService service = new ParkingLayoutService(new StubLayoutRepository(dto));
        Optional<FloorLayoutDto> result = service.getFloorLayout(floorId);

        assertTrue(result.isPresent());
        assertEquals(1, result.get().getSections().size());
        assertEquals("A-01", result.get().getSections().get(0).getSlots().get(0).getSlotNumber());
    }

    private static final class StubLayoutRepository extends ParkingLayoutRepository {
        private final FloorLayoutDto stubbed;

        StubLayoutRepository(FloorLayoutDto stubbed) {
            super(null);
            this.stubbed = stubbed;
        }

        @Override
        public Optional<FloorLayoutDto> findApprovedFloorLayout(UUID floorId) {
            return Optional.ofNullable(stubbed);
        }
    }
}
