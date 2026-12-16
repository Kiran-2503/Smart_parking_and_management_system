package com.smartpark.service;

import com.smartpark.dto.AdminAnalyticsDto;
import com.smartpark.dto.OwnerAnalyticsDto;
import com.smartpark.model.Profile;
import com.smartpark.model.UserRole;
import com.smartpark.repository.AdminAnalyticsRepository;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * Business service for platform-wide Admin Analytics, User Governance, and Audit Trail.
 */
public class AdminAnalyticsService {

    private static final long MAX_RANGE_DAYS = 365;
    private final AdminAnalyticsRepository repository;

    public AdminAnalyticsService() {
        this(new AdminAnalyticsRepository());
    }

    public AdminAnalyticsService(AdminAnalyticsRepository repository) {
        this.repository = repository;
    }

    public AdminAnalyticsDto getPlatformAnalytics(Profile actor, LocalDate startDate, LocalDate endDate)
            throws SQLException {
        requireAdmin(actor);
        LocalDate end = endDate != null ? endDate : LocalDate.now();
        LocalDate start = startDate != null ? startDate : end.minusDays(29);
        if (end.isBefore(start)) {
            throw new IllegalArgumentException("endDate must not be before startDate.");
        }
        if (ChronoUnit.DAYS.between(start, end) > MAX_RANGE_DAYS) {
            throw new IllegalArgumentException("Date range cannot exceed 365 days.");
        }
        return repository.getPlatformAnalytics(start, end);
    }

    public List<AdminAnalyticsDto.UserSummary> listUsers(Profile actor, String query) throws SQLException {
        requireAdmin(actor);
        return repository.listUsers(query);
    }

    public List<AdminAnalyticsDto.AuditLogEntry> listAuditLogs(Profile actor) throws SQLException {
        requireAdmin(actor);
        return repository.listAuditLogs();
    }

    public String toCsv(AdminAnalyticsDto dto) {
        StringBuilder sb = new StringBuilder();
        sb.append("Facility,Total Slots,Available Slots,Reservations,Revenue (INR)\n");
        for (OwnerAnalyticsDto.FacilityMetric m : dto.getTopFacilities()) {
            sb.append('"').append(m.getFacilityName().replace("\"", "\"\"")).append('"').append(',')
              .append(m.getTotalSlots()).append(',')
              .append(m.getAvailableSlots()).append(',')
              .append(m.getReservationsCount()).append(',')
              .append(m.getRevenueInr().toPlainString()).append('\n');
        }
        return sb.toString();
    }

    private static void requireAdmin(Profile actor) {
        if (actor == null || actor.getRole() != UserRole.ADMIN) {
            throw new SecurityException("Administrator access required.");
        }
    }
}
