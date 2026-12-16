package com.smartpark.service;

import com.smartpark.dto.OwnerAnalyticsDto;
import com.smartpark.model.Profile;
import com.smartpark.model.UserRole;
import com.smartpark.repository.OwnerAnalyticsRepository;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

/**
 * Business service for owner analytics, date-range validation, and CSV export.
 */
public class OwnerAnalyticsService {

    private static final long MAX_RANGE_DAYS = 365;

    private final OwnerAnalyticsRepository repository;
    private final OwnerFacilityService facilityService;

    public OwnerAnalyticsService() {
        this(new OwnerAnalyticsRepository(), new OwnerFacilityService());
    }

    public OwnerAnalyticsService(OwnerAnalyticsRepository repository, OwnerFacilityService facilityService) {
        this.repository = repository;
        this.facilityService = facilityService;
    }

    public OwnerAnalyticsDto getAnalytics(Profile actor, UUID facilityId, LocalDate startDate, LocalDate endDate)
            throws SQLException {
        if (actor == null || (actor.getRole() != UserRole.OWNER && actor.getRole() != UserRole.ADMIN)) {
            throw new SecurityException("Owner or administrator access required.");
        }

        LocalDate end = endDate != null ? endDate : LocalDate.now();
        LocalDate start = startDate != null ? startDate : end.minusDays(29);

        if (end.isBefore(start)) {
            throw new IllegalArgumentException("endDate must not be before startDate.");
        }
        if (ChronoUnit.DAYS.between(start, end) > MAX_RANGE_DAYS) {
            throw new IllegalArgumentException("Date range cannot exceed 365 days.");
        }

        if (facilityId != null) {
            facilityService.getFacility(actor, facilityId);
        }

        return repository.getAnalytics(actor.getId(), facilityId, start, end);
    }

    public String toCsv(OwnerAnalyticsDto dto) {
        StringBuilder sb = new StringBuilder();
        sb.append("Facility,Total Slots,Available Slots,Reservations,Revenue (INR)\n");
        for (OwnerAnalyticsDto.FacilityMetric m : dto.getFacilityPerformance()) {
            sb.append('"').append(m.getFacilityName().replace("\"", "\"\"")).append('"').append(',')
              .append(m.getTotalSlots()).append(',')
              .append(m.getAvailableSlots()).append(',')
              .append(m.getReservationsCount()).append(',')
              .append(m.getRevenueInr().toPlainString()).append('\n');
        }
        return sb.toString();
    }
}
