package com.smartpark.service;

import com.smartpark.dto.FloorLayoutDto;
import com.smartpark.repository.ParkingLayoutRepository;

import java.sql.SQLException;
import java.util.Optional;
import java.util.UUID;

/**
 * Business service for retrieving 3D floor layouts of APPROVED parking facilities.
 */
public class ParkingLayoutService {

    private final ParkingLayoutRepository layoutRepository;

    public ParkingLayoutService() {
        this(new ParkingLayoutRepository());
    }

    public ParkingLayoutService(ParkingLayoutRepository layoutRepository) {
        this.layoutRepository = layoutRepository;
    }

    public Optional<FloorLayoutDto> getFloorLayout(UUID floorId) throws SQLException {
        if (floorId == null) {
            throw new IllegalArgumentException("Floor ID is required.");
        }
        return layoutRepository.findApprovedFloorLayout(floorId);
    }
}
