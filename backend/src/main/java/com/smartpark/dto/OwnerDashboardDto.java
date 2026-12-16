package com.smartpark.dto;

import java.util.Collections;
import java.util.List;

/**
 * Immutable DTO representing the owner dashboard summary counts and facilities.
 */
public final class OwnerDashboardDto {

    private final int totalFacilities;
    private final int approvedCount;
    private final int pendingCount;
    private final int rejectedCount;
    private final int changesRequestedCount;
    private final int suspendedCount;
    private final List<OwnerFacilityDto> facilities;

    public OwnerDashboardDto(int totalFacilities, int approvedCount, int pendingCount,
                             int rejectedCount, int changesRequestedCount, int suspendedCount,
                             List<OwnerFacilityDto> facilities) {
        this.totalFacilities = totalFacilities;
        this.approvedCount = approvedCount;
        this.pendingCount = pendingCount;
        this.rejectedCount = rejectedCount;
        this.changesRequestedCount = changesRequestedCount;
        this.suspendedCount = suspendedCount;
        this.facilities = Collections.unmodifiableList(facilities);
    }

    public int getTotalFacilities() { return totalFacilities; }
    public int getApprovedCount() { return approvedCount; }
    public int getPendingCount() { return pendingCount; }
    public int getRejectedCount() { return rejectedCount; }
    public int getChangesRequestedCount() { return changesRequestedCount; }
    public int getSuspendedCount() { return suspendedCount; }
    public List<OwnerFacilityDto> getFacilities() { return facilities; }
}
