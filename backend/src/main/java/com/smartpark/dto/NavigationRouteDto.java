package com.smartpark.dto;

import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * Immutable DTO representing a computed indoor navigation route from entrance to slot.
 */
public final class NavigationRouteDto {

    private final boolean available;
    private final String message;
    private final UUID destinationSlotId;
    private final UUID destinationFloorId;
    private final double totalDistance;
    private final List<NavigationNodeDto> waypoints;
    private final List<String> instructions;

    public NavigationRouteDto(boolean available, String message, UUID destinationSlotId,
                              UUID destinationFloorId, double totalDistance,
                              List<NavigationNodeDto> waypoints, List<String> instructions) {
        this.available = available;
        this.message = message;
        this.destinationSlotId = destinationSlotId;
        this.destinationFloorId = destinationFloorId;
        this.totalDistance = totalDistance;
        this.waypoints = Collections.unmodifiableList(waypoints);
        this.instructions = Collections.unmodifiableList(instructions);
    }

    public static NavigationRouteDto unavailable(UUID slotId, String message) {
        return new NavigationRouteDto(false, message, slotId, null, 0.0, List.of(), List.of());
    }

    public boolean isAvailable() { return available; }
    public String getMessage() { return message; }
    public UUID getDestinationSlotId() { return destinationSlotId; }
    public UUID getDestinationFloorId() { return destinationFloorId; }
    public double getTotalDistance() { return totalDistance; }
    public List<NavigationNodeDto> getWaypoints() { return waypoints; }
    public List<String> getInstructions() { return instructions; }
}
