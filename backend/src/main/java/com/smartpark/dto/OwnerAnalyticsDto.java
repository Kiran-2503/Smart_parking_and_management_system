package com.smartpark.dto;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * Immutable DTO holding owner analytics KPIs, chart series, and facility performance.
 */
public final class OwnerAnalyticsDto {

    public static final class LabelValue {
        private final String label;
        private final BigDecimal value;

        public LabelValue(String label, BigDecimal value) {
            this.label = label;
            this.value = value;
        }

        public String getLabel() { return label; }
        public BigDecimal getValue() { return value; }
    }

    public static final class FacilityMetric {
        private final UUID facilityId;
        private final String facilityName;
        private final int totalSlots;
        private final int availableSlots;
        private final int reservationsCount;
        private final BigDecimal revenueInr;

        public FacilityMetric(UUID facilityId, String facilityName, int totalSlots,
                              int availableSlots, int reservationsCount, BigDecimal revenueInr) {
            this.facilityId = facilityId;
            this.facilityName = facilityName;
            this.totalSlots = totalSlots;
            this.availableSlots = availableSlots;
            this.reservationsCount = reservationsCount;
            this.revenueInr = revenueInr;
        }

        public UUID getFacilityId() { return facilityId; }
        public String getFacilityName() { return facilityName; }
        public int getTotalSlots() { return totalSlots; }
        public int getAvailableSlots() { return availableSlots; }
        public int getReservationsCount() { return reservationsCount; }
        public BigDecimal getRevenueInr() { return revenueInr; }
    }

    private final BigDecimal totalRevenue;
    private final BigDecimal todayRevenue;
    private final BigDecimal monthlyRevenue;
    private final int totalReservations;
    private final int activeSessions;
    private final int completedReservations;
    private final int cancelledReservations;
    private final BigDecimal averageBookingValue;
    private final double occupancyRatePercent;
    private final int availableSlots;
    private final int totalSlots;
    private final List<LabelValue> dailyRevenue;
    private final List<LabelValue> dailyReservations;
    private final List<LabelValue> peakHours;
    private final List<LabelValue> paymentMethods;
    private final List<FacilityMetric> facilityPerformance;

    public OwnerAnalyticsDto(BigDecimal totalRevenue, BigDecimal todayRevenue, BigDecimal monthlyRevenue,
                             int totalReservations, int activeSessions, int completedReservations,
                             int cancelledReservations, BigDecimal averageBookingValue,
                             double occupancyRatePercent, int availableSlots, int totalSlots,
                             List<LabelValue> dailyRevenue, List<LabelValue> dailyReservations,
                             List<LabelValue> peakHours, List<LabelValue> paymentMethods,
                             List<FacilityMetric> facilityPerformance) {
        this.totalRevenue = totalRevenue;
        this.todayRevenue = todayRevenue;
        this.monthlyRevenue = monthlyRevenue;
        this.totalReservations = totalReservations;
        this.activeSessions = activeSessions;
        this.completedReservations = completedReservations;
        this.cancelledReservations = cancelledReservations;
        this.averageBookingValue = averageBookingValue;
        this.occupancyRatePercent = occupancyRatePercent;
        this.availableSlots = availableSlots;
        this.totalSlots = totalSlots;
        this.dailyRevenue = Collections.unmodifiableList(dailyRevenue);
        this.dailyReservations = Collections.unmodifiableList(dailyReservations);
        this.peakHours = Collections.unmodifiableList(peakHours);
        this.paymentMethods = Collections.unmodifiableList(paymentMethods);
        this.facilityPerformance = Collections.unmodifiableList(facilityPerformance);
    }

    public BigDecimal getTotalRevenue() { return totalRevenue; }
    public BigDecimal getTodayRevenue() { return todayRevenue; }
    public BigDecimal getMonthlyRevenue() { return monthlyRevenue; }
    public int getTotalReservations() { return totalReservations; }
    public int getActiveSessions() { return activeSessions; }
    public int getCompletedReservations() { return completedReservations; }
    public int getCancelledReservations() { return cancelledReservations; }
    public BigDecimal getAverageBookingValue() { return averageBookingValue; }
    public double getOccupancyRatePercent() { return occupancyRatePercent; }
    public int getAvailableSlots() { return availableSlots; }
    public int getTotalSlots() { return totalSlots; }
    public List<LabelValue> getDailyRevenue() { return dailyRevenue; }
    public List<LabelValue> getDailyReservations() { return dailyReservations; }
    public List<LabelValue> getPeakHours() { return peakHours; }
    public List<LabelValue> getPaymentMethods() { return paymentMethods; }
    public List<FacilityMetric> getFacilityPerformance() { return facilityPerformance; }
}
