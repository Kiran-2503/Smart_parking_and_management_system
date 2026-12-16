package com.smartpark.service;

import com.smartpark.dto.AdminAnalyticsDto;
import com.smartpark.dto.OwnerAnalyticsDto;
import com.smartpark.model.Profile;
import com.smartpark.model.UserRole;
import com.smartpark.repository.AdminAnalyticsRepository;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AdminAnalyticsServiceTest {

    private static final UUID ADMIN_ID = UUID.fromString("44444444-4444-4444-4444-444444444444");
    private static final UUID OWNER_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");

    private static Profile admin() {
        return new Profile(ADMIN_ID, UserRole.ADMIN, "Admin", null, null, OffsetDateTime.now(), OffsetDateTime.now());
    }

    private static Profile owner() {
        return new Profile(OWNER_ID, UserRole.OWNER, "Owner", null, null, OffsetDateTime.now(), OffsetDateTime.now());
    }

    @Test
    void rejectsNonAdminAndInvalidDateRanges() {
        AdminAnalyticsService service = new AdminAnalyticsService(new StubRepo());
        LocalDate today = LocalDate.now();

        assertThrows(SecurityException.class, () -> service.getPlatformAnalytics(owner(), today.minusDays(7), today));
        assertThrows(SecurityException.class, () -> service.listUsers(owner(), null));
        assertThrows(SecurityException.class, () -> service.listAuditLogs(owner()));
        assertThrows(IllegalArgumentException.class, () -> service.getPlatformAnalytics(admin(), today, today.minusDays(1)));
        assertThrows(IllegalArgumentException.class, () -> service.getPlatformAnalytics(admin(), today.minusDays(400), today));
    }

    @Test
    void returnsPlatformKpisAndCsv() throws SQLException {
        AdminAnalyticsService service = new AdminAnalyticsService(new StubRepo());
        AdminAnalyticsDto dto = service.getPlatformAnalytics(admin(), LocalDate.now().minusDays(7), LocalDate.now());

        assertEquals(25, dto.getTotalUsers());
        assertEquals(new BigDecimal("1250.00"), dto.getTotalPaymentVolume());
        String csv = service.toCsv(dto);
        assertTrue(csv.contains("Facility,Total Slots,Available Slots,Reservations,Revenue (INR)"));
        assertTrue(csv.contains("\"Central Hub\",50,30,12,1250.00"));
    }

    private static final class StubRepo extends AdminAnalyticsRepository {
        StubRepo() { super(null); }

        @Override
        public AdminAnalyticsDto getPlatformAnalytics(LocalDate start, LocalDate end) {
            return new AdminAnalyticsDto(
                    25, 20, 4, 1, 5, 3, 1, 1, 0,
                    6, 12, 100, 70, 20, 10, 15, 2, 10, 3,
                    new BigDecimal("1250.00"), 12,
                    List.of(new OwnerAnalyticsDto.LabelValue("2026-12-16", new BigDecimal("5"))),
                    List.of(new OwnerAnalyticsDto.LabelValue("2026-12-16", new BigDecimal("500.00"))),
                    List.of(new OwnerAnalyticsDto.FacilityMetric(UUID.randomUUID(), "Central Hub", 50, 30, 12, new BigDecimal("1250.00")))
            );
        }
    }
}
