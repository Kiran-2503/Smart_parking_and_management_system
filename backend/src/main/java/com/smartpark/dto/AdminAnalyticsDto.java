package com.smartpark.dto;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * Immutable DTOs for platform-wide Admin Analytics, Governance, and Audit Trail.
 */
public final class AdminAnalyticsDto {

    public static final class UserSummary {
        public final UUID id;
        public final String role;
        public final String fullName;
        public final OffsetDateTime createdAt;

        public UserSummary(UUID id, String role, String fullName, OffsetDateTime createdAt) {
            this.id = id;
            this.role = role;
            this.fullName = fullName;
            this.createdAt = createdAt;
        }
    }

    public static final class AuditLogEntry {
        public final UUID id;
        public final UUID adminId;
        public final String adminName;
        public final String action;
        public final String targetType;
        public final UUID targetId;
        public final String details;
        public final OffsetDateTime createdAt;

        public AuditLogEntry(UUID id, UUID adminId, String adminName, String action,
                             String targetType, UUID targetId, String details, OffsetDateTime createdAt) {
            this.id = id;
            this.adminId = adminId;
            this.adminName = adminName;
            this.action = action;
            this.targetType = targetType;
            this.targetId = targetId;
            this.details = details;
            this.createdAt = createdAt;
        }
    }

    private final int totalUsers;
    private final int customerCount;
    private final int ownerCount;
    private final int adminCount;
    private final int totalFacilities;
    private final int approvedFacilities;
    private final int pendingFacilities;
    private final int rejectedFacilities;
    private final int suspendedFacilities;
    private final int totalBuildings;
    private final int totalFloors;
    private final int totalSlots;
    private final int availableSlots;
    private final int occupiedSlots;
    private final int reservedSlots;
    private final int totalReservations;
    private final int activeSessions;
    private final int completedReservations;
    private final int cancelledReservations;
    private final BigDecimal totalPaymentVolume;
    private final int paidTransactions;
    private final List<OwnerAnalyticsDto.LabelValue> reservationTrends;
    private final List<OwnerAnalyticsDto.LabelValue> revenueTrends;
    private final List<OwnerAnalyticsDto.FacilityMetric> topFacilities;

    public AdminAnalyticsDto(int totalUsers, int customerCount, int ownerCount, int adminCount,
                             int totalFacilities, int approvedFacilities, int pendingFacilities,
                             int rejectedFacilities, int suspendedFacilities,
                             int totalBuildings, int totalFloors, int totalSlots,
                             int availableSlots, int occupiedSlots, int reservedSlots,
                             int totalReservations, int activeSessions, int completedReservations,
                             int cancelledReservations, BigDecimal totalPaymentVolume, int paidTransactions,
                             List<OwnerAnalyticsDto.LabelValue> reservationTrends,
                             List<OwnerAnalyticsDto.LabelValue> revenueTrends,
                             List<OwnerAnalyticsDto.FacilityMetric> topFacilities) {
        this.totalUsers = totalUsers;
        this.customerCount = customerCount;
        this.ownerCount = ownerCount;
        this.adminCount = adminCount;
        this.totalFacilities = totalFacilities;
        this.approvedFacilities = approvedFacilities;
        this.pendingFacilities = pendingFacilities;
        this.rejectedFacilities = rejectedFacilities;
        this.suspendedFacilities = suspendedFacilities;
        this.totalBuildings = totalBuildings;
        this.totalFloors = totalFloors;
        this.totalSlots = totalSlots;
        this.availableSlots = availableSlots;
        this.occupiedSlots = occupiedSlots;
        this.reservedSlots = reservedSlots;
        this.totalReservations = totalReservations;
        this.activeSessions = activeSessions;
        this.completedReservations = completedReservations;
        this.cancelledReservations = cancelledReservations;
        this.totalPaymentVolume = totalPaymentVolume;
        this.paidTransactions = paidTransactions;
        this.reservationTrends = Collections.unmodifiableList(reservationTrends);
        this.revenueTrends = Collections.unmodifiableList(revenueTrends);
        this.topFacilities = Collections.unmodifiableList(topFacilities);
    }

    public int getTotalUsers() { return totalUsers; }
    public int getCustomerCount() { return customerCount; }
    public int getOwnerCount() { return ownerCount; }
    public int getAdminCount() { return adminCount; }
    public int getTotalFacilities() { return totalFacilities; }
    public int getApprovedFacilities() { return approvedFacilities; }
    public int getPendingFacilities() { return pendingFacilities; }
    public int getRejectedFacilities() { return rejectedFacilities; }
    public int getSuspendedFacilities() { return suspendedFacilities; }
    public int getTotalBuildings() { return totalBuildings; }
    public int getTotalFloors() { return totalFloors; }
    public int getTotalSlots() { return totalSlots; }
    public int getAvailableSlots() { return availableSlots; }
    public int getOccupiedSlots() { return occupiedSlots; }
    public int getReservedSlots() { return reservedSlots; }
    public int getTotalReservations() { return totalReservations; }
    public int getActiveSessions() { return activeSessions; }
    public int getCompletedReservations() { return completedReservations; }
    public int getCancelledReservations() { return cancelledReservations; }
    public BigDecimal getTotalPaymentVolume() { return totalPaymentVolume; }
    public int getPaidTransactions() { return paidTransactions; }
    public List<OwnerAnalyticsDto.LabelValue> getReservationTrends() { return reservationTrends; }
    public List<OwnerAnalyticsDto.LabelValue> getRevenueTrends() { return revenueTrends; }
    public List<OwnerAnalyticsDto.FacilityMetric> getTopFacilities() { return topFacilities; }
}
