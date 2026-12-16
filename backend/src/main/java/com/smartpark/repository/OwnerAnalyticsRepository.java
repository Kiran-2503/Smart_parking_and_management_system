package com.smartpark.repository;

import com.smartpark.dto.OwnerAnalyticsDto;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * JDBC repository for server-side owner analytics and revenue aggregation.
 */
public class OwnerAnalyticsRepository {

    private final DatabaseConnectionProvider connectionProvider;

    public OwnerAnalyticsRepository() {
        this(new HikariConnectionProvider());
    }

    public OwnerAnalyticsRepository(DatabaseConnectionProvider connectionProvider) {
        this.connectionProvider = connectionProvider;
    }

    public OwnerAnalyticsDto getAnalytics(UUID ownerId, UUID facilityId, LocalDate startDate, LocalDate endDate)
            throws SQLException {
        try (Connection conn = connectionProvider.getConnection()) {
            // 1. Revenue KPIs
            BigDecimal totalRevenue = BigDecimal.ZERO;
            BigDecimal todayRevenue = BigDecimal.ZERO;
            BigDecimal monthlyRevenue = BigDecimal.ZERO;
            int paidCount = 0;

            String revSql =
                    "SELECT " +
                    "  COALESCE(SUM(p.amount_inr) FILTER (WHERE p.status = 'PAID' AND p.created_at::date BETWEEN ? AND ?), 0) AS range_rev, " +
                    "  COALESCE(SUM(p.amount_inr) FILTER (WHERE p.status = 'PAID' AND p.created_at::date = CURRENT_DATE), 0) AS today_rev, " +
                    "  COALESCE(SUM(p.amount_inr) FILTER (WHERE p.status = 'PAID' AND date_trunc('month', p.created_at) = date_trunc('month', CURRENT_DATE)), 0) AS month_rev, " +
                    "  COUNT(p.id) FILTER (WHERE p.status = 'PAID' AND p.created_at::date BETWEEN ? AND ?)::int AS paid_cnt " +
                    "FROM public.payments p " +
                    "JOIN public.parking_facilities pf ON pf.id = p.facility_id " +
                    "WHERE pf.owner_id = ?" + (facilityId != null ? " AND pf.id = ?" : "");

            try (PreparedStatement ps = conn.prepareStatement(revSql)) {
                ps.setObject(1, startDate);
                ps.setObject(2, endDate);
                ps.setObject(3, startDate);
                ps.setObject(4, endDate);
                ps.setObject(5, ownerId);
                if (facilityId != null) ps.setObject(6, facilityId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        totalRevenue = rs.getBigDecimal("range_rev");
                        todayRevenue = rs.getBigDecimal("today_rev");
                        monthlyRevenue = rs.getBigDecimal("month_rev");
                        paidCount = rs.getInt("paid_cnt");
                    }
                }
            }

            BigDecimal avgBooking = paidCount > 0
                    ? totalRevenue.divide(BigDecimal.valueOf(paidCount), 2, RoundingMode.HALF_UP)
                    : BigDecimal.ZERO;

            // 2. Reservation KPIs
            int totalRes = 0, completedRes = 0, cancelledRes = 0;
            String resSql =
                    "SELECT " +
                    "  COUNT(r.id)::int AS total_res, " +
                    "  COUNT(r.id) FILTER (WHERE r.status = 'COMPLETED')::int AS comp_res, " +
                    "  COUNT(r.id) FILTER (WHERE r.status = 'CANCELLED')::int AS canc_res " +
                    "FROM public.reservations r " +
                    "JOIN public.parking_facilities pf ON pf.id = r.facility_id " +
                    "WHERE pf.owner_id = ? AND r.created_at::date BETWEEN ? AND ?" +
                    (facilityId != null ? " AND pf.id = ?" : "");

            try (PreparedStatement ps = conn.prepareStatement(resSql)) {
                ps.setObject(1, ownerId);
                ps.setObject(2, startDate);
                ps.setObject(3, endDate);
                if (facilityId != null) ps.setObject(4, facilityId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        totalRes = rs.getInt("total_res");
                        completedRes = rs.getInt("comp_res");
                        cancelledRes = rs.getInt("canc_res");
                    }
                }
            }

            // 3. Active sessions & slot occupancy
            int activeSessions = 0;
            String sessSql =
                    "SELECT COUNT(ps.id)::int AS active_cnt " +
                    "FROM public.parking_sessions ps " +
                    "JOIN public.parking_facilities pf ON pf.id = ps.facility_id " +
                    "WHERE pf.owner_id = ? AND ps.status = 'ACTIVE'" +
                    (facilityId != null ? " AND pf.id = ?" : "");
            try (PreparedStatement ps = conn.prepareStatement(sessSql)) {
                ps.setObject(1, ownerId);
                if (facilityId != null) ps.setObject(2, facilityId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) activeSessions = rs.getInt("active_cnt");
                }
            }

            int totalSlots = 0, availableSlots = 0, occupiedOrReserved = 0;
            String slotSql =
                    "SELECT " +
                    "  COUNT(psl.id)::int AS total_slots, " +
                    "  COUNT(psl.id) FILTER (WHERE psl.status = 'AVAILABLE')::int AS avail_slots, " +
                    "  COUNT(psl.id) FILTER (WHERE psl.status IN ('OCCUPIED', 'RESERVED'))::int AS busy_slots " +
                    "FROM public.parking_slots psl " +
                    "JOIN public.parking_sections psec ON psec.id = psl.section_id " +
                    "JOIN public.parking_floors pfl ON pfl.id = psec.floor_id " +
                    "JOIN public.parking_buildings pb ON pb.id = pfl.building_id " +
                    "JOIN public.parking_facilities pf ON pf.id = pb.facility_id " +
                    "WHERE pf.owner_id = ?" + (facilityId != null ? " AND pf.id = ?" : "");
            try (PreparedStatement ps = conn.prepareStatement(slotSql)) {
                ps.setObject(1, ownerId);
                if (facilityId != null) ps.setObject(2, facilityId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        totalSlots = rs.getInt("total_slots");
                        availableSlots = rs.getInt("avail_slots");
                        occupiedOrReserved = rs.getInt("busy_slots");
                    }
                }
            }

            double occupancyRate = totalSlots > 0
                    ? Math.round((occupiedOrReserved * 10000.0) / totalSlots) / 100.0
                    : 0.0;

            // 4. Series
            List<OwnerAnalyticsDto.LabelValue> dailyRev = querySeries(conn,
                    "SELECT p.created_at::date::text AS lbl, COALESCE(SUM(p.amount_inr), 0) AS val " +
                    "FROM public.payments p JOIN public.parking_facilities pf ON pf.id = p.facility_id " +
                    "WHERE pf.owner_id = ? AND p.status = 'PAID' AND p.created_at::date BETWEEN ? AND ? " +
                    (facilityId != null ? "AND pf.id = ? " : "") +
                    "GROUP BY p.created_at::date ORDER BY p.created_at::date ASC",
                    ownerId, facilityId, startDate, endDate);

            List<OwnerAnalyticsDto.LabelValue> dailyRes = querySeries(conn,
                    "SELECT r.created_at::date::text AS lbl, COUNT(r.id)::numeric AS val " +
                    "FROM public.reservations r JOIN public.parking_facilities pf ON pf.id = r.facility_id " +
                    "WHERE pf.owner_id = ? AND r.created_at::date BETWEEN ? AND ? " +
                    (facilityId != null ? "AND pf.id = ? " : "") +
                    "GROUP BY r.created_at::date ORDER BY r.created_at::date ASC",
                    ownerId, facilityId, startDate, endDate);

            List<OwnerAnalyticsDto.LabelValue> peakHours = querySeries(conn,
                    "SELECT LPAD(EXTRACT(HOUR FROM ps.entry_time)::int::text, 2, '0') || ':00' AS lbl, COUNT(ps.id)::numeric AS val " +
                    "FROM public.parking_sessions ps JOIN public.parking_facilities pf ON pf.id = ps.facility_id " +
                    "WHERE pf.owner_id = ? AND ps.entry_time::date BETWEEN ? AND ? " +
                    (facilityId != null ? "AND pf.id = ? " : "") +
                    "GROUP BY EXTRACT(HOUR FROM ps.entry_time)::int ORDER BY EXTRACT(HOUR FROM ps.entry_time)::int ASC",
                    ownerId, facilityId, startDate, endDate);

            List<OwnerAnalyticsDto.LabelValue> paymentMethods = querySeries(conn,
                    "SELECT COALESCE(p.payment_method, 'UNKNOWN') AS lbl, COUNT(p.id)::numeric AS val " +
                    "FROM public.payments p JOIN public.parking_facilities pf ON pf.id = p.facility_id " +
                    "WHERE pf.owner_id = ? AND p.status = 'PAID' AND p.created_at::date BETWEEN ? AND ? " +
                    (facilityId != null ? "AND pf.id = ? " : "") +
                    "GROUP BY COALESCE(p.payment_method, 'UNKNOWN')",
                    ownerId, facilityId, startDate, endDate);

            List<OwnerAnalyticsDto.FacilityMetric> facilityPerf = queryFacilityPerformance(
                    conn, ownerId, facilityId, startDate, endDate);

            return new OwnerAnalyticsDto(
                    totalRevenue, todayRevenue, monthlyRevenue,
                    totalRes, activeSessions, completedRes, cancelledRes,
                    avgBooking, occupancyRate, availableSlots, totalSlots,
                    dailyRev, dailyRes, peakHours, paymentMethods, facilityPerf
            );
        }
    }

    private List<OwnerAnalyticsDto.LabelValue> querySeries(
            Connection conn, String sql, UUID ownerId, UUID facilityId, LocalDate start, LocalDate end)
            throws SQLException {
        List<OwnerAnalyticsDto.LabelValue> list = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setObject(1, ownerId);
            ps.setObject(2, start);
            ps.setObject(3, end);
            if (facilityId != null) ps.setObject(4, facilityId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new OwnerAnalyticsDto.LabelValue(rs.getString("lbl"), rs.getBigDecimal("val")));
                }
            }
        }
        return list;
    }

    private List<OwnerAnalyticsDto.FacilityMetric> queryFacilityPerformance(
            Connection conn, UUID ownerId, UUID facilityId, LocalDate start, LocalDate end)
            throws SQLException {
        String sql =
                "SELECT pf.id, pf.name, " +
                "  (SELECT COUNT(psl.id)::int FROM public.parking_slots psl " +
                "   JOIN public.parking_sections psec ON psec.id = psl.section_id " +
                "   JOIN public.parking_floors pfl ON pfl.id = psec.floor_id " +
                "   JOIN public.parking_buildings pb ON pb.id = pfl.building_id " +
                "   WHERE pb.facility_id = pf.id) AS total_slots, " +
                "  (SELECT COUNT(psl.id)::int FROM public.parking_slots psl " +
                "   JOIN public.parking_sections psec ON psec.id = psl.section_id " +
                "   JOIN public.parking_floors pfl ON pfl.id = psec.floor_id " +
                "   JOIN public.parking_buildings pb ON pb.id = pfl.building_id " +
                "   WHERE pb.facility_id = pf.id AND psl.status = 'AVAILABLE') AS avail_slots, " +
                "  (SELECT COUNT(r.id)::int FROM public.reservations r " +
                "   WHERE r.facility_id = pf.id AND r.created_at::date BETWEEN ? AND ?) AS res_cnt, " +
                "  (SELECT COALESCE(SUM(p.amount_inr), 0) FROM public.payments p " +
                "   WHERE p.facility_id = pf.id AND p.status = 'PAID' AND p.created_at::date BETWEEN ? AND ?) AS rev_inr " +
                "FROM public.parking_facilities pf " +
                "WHERE pf.owner_id = ?" + (facilityId != null ? " AND pf.id = ?" : "") +
                " ORDER BY rev_inr DESC, pf.name ASC";

        List<OwnerAnalyticsDto.FacilityMetric> list = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setObject(1, start);
            ps.setObject(2, end);
            ps.setObject(3, start);
            ps.setObject(4, end);
            ps.setObject(5, ownerId);
            if (facilityId != null) ps.setObject(6, facilityId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new OwnerAnalyticsDto.FacilityMetric(
                            rs.getObject("id", UUID.class),
                            rs.getString("name"),
                            rs.getInt("total_slots"),
                            rs.getInt("avail_slots"),
                            rs.getInt("res_cnt"),
                            rs.getBigDecimal("rev_inr")
                    ));
                }
            }
        }
        return list;
    }
}
