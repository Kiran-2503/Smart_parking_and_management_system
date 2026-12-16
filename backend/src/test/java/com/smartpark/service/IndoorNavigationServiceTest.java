package com.smartpark.service;

import com.smartpark.dto.NavigationEdgeDto;
import com.smartpark.dto.NavigationNodeDto;
import com.smartpark.dto.NavigationRouteDto;
import com.smartpark.repository.NavigationRepository;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class IndoorNavigationServiceTest {

    private static final UUID BLDG_ID = UUID.randomUUID();
    private static final UUID FL1_ID = UUID.randomUUID();
    private static final UUID FL2_ID = UUID.randomUUID();
    private static final UUID SLOT_ID = UUID.randomUUID();

    private static final UUID ENT_ID = UUID.randomUUID();
    private static final UUID STAIRS_1 = UUID.randomUUID();
    private static final UUID ELEV_1 = UUID.randomUUID();
    private static final UUID ANCHOR_ID = UUID.randomUUID();

    @Test
    void routesViaStairsByDefaultAndViaElevatorWhenAccessible() throws SQLException {
        NavigationRepository repo = new NavigationRepository(null) {
            @Override
            public Optional<SlotTarget> findSlotTarget(UUID slotId) {
                return Optional.of(new SlotTarget(SLOT_ID, BLDG_ID, FL2_ID, "APPROVED"));
            }

            @Override
            public List<NavigationNodeDto> listNodesByBuilding(UUID buildingId) {
                return List.of(
                        new NavigationNodeDto(ENT_ID, BLDG_ID, FL1_ID, 1, "Ground", "ENTRANCE", "Main Entrance",
                                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, true, null),
                        new NavigationNodeDto(STAIRS_1, BLDG_ID, FL1_ID, 1, "Ground", "STAIRS", "Stairwell A",
                                new BigDecimal("5"), BigDecimal.ZERO, BigDecimal.ZERO, false, null),
                        new NavigationNodeDto(ELEV_1, BLDG_ID, FL1_ID, 1, "Ground", "ELEVATOR", "Lift A",
                                new BigDecimal("8"), BigDecimal.ZERO, BigDecimal.ZERO, true, null),
                        new NavigationNodeDto(ANCHOR_ID, BLDG_ID, FL2_ID, 2, "Level 2", "SLOT_ANCHOR", "Slot A-01",
                                new BigDecimal("10"), BigDecimal.ZERO, BigDecimal.ZERO, true, SLOT_ID)
                );
            }

            @Override
            public List<NavigationEdgeDto> listEdgesByBuilding(UUID buildingId) {
                return List.of(
                        new NavigationEdgeDto(UUID.randomUUID(), BLDG_ID, ENT_ID, STAIRS_1,
                                new BigDecimal("3.0"), false, "Walk to Stairwell A", true),
                        new NavigationEdgeDto(UUID.randomUUID(), BLDG_ID, STAIRS_1, ANCHOR_ID,
                                new BigDecimal("4.0"), false, "Take stairs to Level 2", true),
                        new NavigationEdgeDto(UUID.randomUUID(), BLDG_ID, ENT_ID, ELEV_1,
                                new BigDecimal("6.0"), true, "Walk to Lift A", true),
                        new NavigationEdgeDto(UUID.randomUUID(), BLDG_ID, ELEV_1, ANCHOR_ID,
                                new BigDecimal("6.0"), true, "Take Lift A to Level 2", true)
                );
            }
        };

        IndoorNavigationService service = new IndoorNavigationService(repo, null);

        // Shortest path (7.0) uses stairs
        NavigationRouteDto standard = service.findRouteToSlot(SLOT_ID, false);
        assertTrue(standard.isAvailable());
        assertEquals(7.0, standard.getTotalDistance());
        assertTrue(standard.getWaypoints().stream().anyMatch(n -> "STAIRS".equals(n.getNodeType())));

        // Accessible path (12.0) avoids stairs and uses elevator
        NavigationRouteDto accessible = service.findRouteToSlot(SLOT_ID, true);
        assertTrue(accessible.isAvailable());
        assertEquals(12.0, accessible.getTotalDistance());
        assertFalse(accessible.getWaypoints().stream().anyMatch(n -> "STAIRS".equals(n.getNodeType())));
        assertTrue(accessible.getWaypoints().stream().anyMatch(n -> "ELEVATOR".equals(n.getNodeType())));
    }

    @Test
    void returnsUnavailableWhenPathwayDataIsMissing() throws SQLException {
        NavigationRepository repo = new NavigationRepository(null) {
            @Override
            public Optional<SlotTarget> findSlotTarget(UUID slotId) {
                return Optional.of(new SlotTarget(SLOT_ID, BLDG_ID, FL1_ID, "APPROVED"));
            }

            @Override
            public List<NavigationNodeDto> listNodesByBuilding(UUID buildingId) {
                return List.of();
            }

            @Override
            public List<NavigationEdgeDto> listEdgesByBuilding(UUID buildingId) {
                return List.of();
            }
        };

        IndoorNavigationService service = new IndoorNavigationService(repo, null);
        NavigationRouteDto route = service.findRouteToSlot(SLOT_ID, false);
        assertFalse(route.isAvailable());
    }
}
