package com.smartpark.service;

import com.smartpark.dto.OwnerAnalyticsDto;
import com.smartpark.dto.OwnerFacilityDto;
import com.smartpark.model.Profile;
import com.smartpark.model.UserRole;
import com.smartpark.repository.OwnerAnalyticsRepository;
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

class OwnerAnalyticsServiceTest {

    private static final UUID OWNER_A = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID CUST_A = UUID.fromString("33333333-3333-3333-3333-333333333333");

    private static Profile ownerA() {
        return new Profile(OWNER_A, UserRole.OWNER, "Owner A", null, null, OffsetDateTime.now(), OffsetDateTime.now());
    }

    private static Profile customerA() {
        return new Profile(CUST_A, UserRole.CUSTOMER, "Cust A", null, null, OffsetDateTime.now(), OffsetDateTime.now());
    }

    @Test
    void rejectsNonOwnerAndInvalidDateRanges() {
        OwnerAnalyticsService service = new OwnerAnalyticsService(new StubAnalyticsRepo(), new StubFacilityService());
        LocalDate today = LocalDate.now();

        assertThrows(SecurityException.class, () -> service.getAnalytics(customerA(), null, today.minusDays(7), today));
        assertThrows(IllegalArgumentException.class, () -> service.getAnalytics(ownerA(), null, today, today.minusDays(1)));
        assertThrows(IllegalArgumentException.class, () -> service.getAnalytics(ownerA(), null, today.minusDays(400), today));
    }

    @Test
    void returnsAnalyticsAndFormatsCsv() throws SQLException {
        OwnerAnalyticsService service = new OwnerAnalyticsService(new StubAnalyticsRepo(), new StubFacilityService());
        OwnerAnalyticsDto dto = service.getAnalytics(ownerA(), null, LocalDate.now().minusDays(7), LocalDate.now());

        assertEquals(new BigDecimal("500.00"), dto.getTotalRevenue());
        assertEquals(25.0, dto.getOccupancyRatePercent());

        String csv = service.toCsv(dto);
        assertTrue(csv.contains("Facility,Total Slots,Available Slots,Reservations,Revenue (INR)"));
        assertTrue(csv.contains("\"Central Hub\",20,15,5,500.00"));
    }

    private static final class StubFacilityService extends OwnerFacilityService {
        StubFacilityService() { super(null); }

        @Override
        public OwnerFacilityDto getFacility(Profile actor, UUID facilityId) {
            return null;
        }
    }

    private static final class StubAnalyticsRepo extends OwnerAnalyticsRepository {
        StubAnalyticsRepo() { super(null); }

        @Override
        public OwnerAnalyticsDto getAnalytics(UUID ownerId, UUID facilityId, LocalDate start, LocalDate end) {
            return new OwnerAnalyticsDto(
                    new BigDecimal("500.00"), new BigDecimal("100.00"), new BigDecimal("500.00"),
                    5, 1, 3, 1, new BigDecimal("100.00"), 25.0, 15, 20,
                    List.of(new OwnerAnalyticsDto.LabelValue("2026-12-16", new BigDecimal("100.00"))),
                    List.of(new OwnerAnalyticsDto.LabelValue("2026-12-16", new BigDecimal("1"))),
                    List.of(new OwnerAnalyticsDto.LabelValue("10:00", new BigDecimal("2"))),
                    List.of(new OwnerAnalyticsDto.LabelValue("RAZORPAY_SANDBOX", new BigDecimal("5"))),
                    List.of(new OwnerAnalyticsDto.FacilityMetric(UUID.randomUUID(), "Central Hub", 20, 15, 5, new BigDecimal("500.00")))
            );
        }
    }
}
