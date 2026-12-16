package com.smartpark.repository;

import com.smartpark.dto.AdminAnalyticsDto;
import com.smartpark.dto.OwnerAnalyticsDto;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * JDBC repository for platform-wide Admin Analytics, User Governance, and Audit Trail.
 */
public class AdminAnalyticsRepository {

    private final DatabaseConnectionProvider connectionProvider;

    public AdminAnalyticsRepository() {
        this(new HikariConnectionProvider());
    }

    public AdminAnalyticsRepository(DatabaseConnectionProvider connectionProvider) {
        this.connectionProvider = connectionProvider;
    }

    public AdminAnalyticsDto getPlatformAnalytics(LocalDate startDate, LocalDate endDate) throws SQLException {
        try (Connection conn = connectionProvider.getConnection()) {
            int totalUsers = 0, customers = 0, owners = 0, admins = 0;
            String userSql =
                    "SELECT COUNT(id)::int AS tot, " +
                    "  COUNT(id) FILTER (WHERE role = 'customer')::int AS cust, " +
                    "  COUNT(id) FILTER (WHERE role = 'owner')::int AS own, " +
                    "  COUNT(id) FILTER (WHERE role = 'admin')::int AS adm " +
                    "FROM public.profiles";
            try (PreparedStatement ps = conn.prepareStatement(userSql); ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    totalUsers = rs.getInt("tot");
                    customers = rs.getInt("cust");
                    owners = rs.getInt("own");
                    admins = rs.getInt("adm");
                }
            }

            int totalFac = 0, appFac = 0, pendFac = 0, rejFac = 0, suspFac = 0;
            String facSql =
                    "SELECT COUNT(id)::int AS tot, " +
                    "  COUNT(id) FILTER (WHERE approval_status = 'APPROVED')::int AS app, " +
                    "  COUNT(id) FILTER (WHERE approval_status = 'PENDING')::int AS pend, " +
                    "  COUNT(id) FILTER (WHERE approval_status = 'REJECTED')::int AS rej, " +
                    "  COUNT(id) FILTER (WHERE approval_status = 'SUSPENDED')::int AS susp " +
                    "FROM public.parking_facilities";
            try (PreparedStatement ps = conn.prepareStatement(facSql); ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    totalFac = rs.getInt("tot");
                    appFac = rs.getInt("app");
                    pendFac = rs.getInt("pend");
                    rejFac = rs.getInt("rej");
                    suspFac = rs.getInt("susp");
                }
            }

            int buildings = queryCount(conn, "SELECT COUNT(id)::int FROM public.parking_buildings");
            int floors = queryCount(conn, "SELECT COUNT(id)::int FROM public.parking_floors");

            int totalSlots = 0, availSlots = 0, occSlots = 0, resSlots = 0;
            String slotSql =
                    "SELECT COUNT(id)::int AS tot, " +
                    "  COUNT(id) FILTER (WHERE status = 'AVAILABLE')::int AS avail, " +
                    "  COUNT(id) FILTER (WHERE status = 'OCCUPIED')::int AS occ, " +
                    "  COUNT(id) FILTER (WHERE status = 'RESERVED')::int AS res " +
                    "FROM public.parking_slots";
            try (PreparedStatement ps = conn.prepareStatement(slotSql); ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    totalSlots = rs.getInt("tot");
                    availSlots = rs.getInt("avail");
                    occSlots = rs.getInt("occ");
                    resSlots = rs.getInt("res");
                }
            }

            int totalRes = 0, compRes = 0, cancRes = 0;
            String resSql =
                    "SELECT COUNT(id)::int AS tot, " +
                    "  COUNT(id) FILTER (WHERE status = 'COMPLETED')::int AS comp, " +
                    "  COUNT(id) FILTER (WHERE status = 'CANCELLED')::int AS canc " +
                    "FROM public.reservations WHERE created_at::date BETWEEN ? AND ?";
            try (PreparedStatement ps = conn.prepareStatement(resSql)) {
                ps.setObject(1, startDate);
                ps.setObject(2, endDate);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        totalRes = rs.getInt("tot");
                        compRes = rs.getInt("comp");
                        cancRes = rs.getInt("canc");
                    }
                }
            }

            int activeSessions = queryCount(conn, "SELECT COUNT(id)::int FROM public.parking_sessions WHERE status = 'ACTIVE'");

            BigDecimal totalPayVol = BigDecimal.ZERO;
            int paidTx = 0;
            String paySql =
                    "SELECT COALESCE(SUM(amount_inr) FILTER (WHERE status = 'PAID'), 0) AS vol, " +
                    "  COUNT(id) FILTER (WHERE status = 'PAID')::int AS cnt " +
                    "FROM public.payments WHERE created_at::date BETWEEN ? AND ?";
            try (PreparedStatement ps = conn.prepareStatement(paySql)) {
                ps.setObject(1, startDate);
                ps.setObject(2, endDate);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        totalPayVol = rs.getBigDecimal("vol");
                        paidTx = rs.getInt("cnt");
                    }
                }
            }

            List<OwnerAnalyticsDto.LabelValue> resTrends = querySeries(conn,
                    "SELECT created_at::date::text AS lbl, COUNT(id)::numeric AS val " +
                    "FROM public.reservations WHERE created_at::date BETWEEN ? AND ? " +
                    "GROUP BY created_at::date ORDER BY created_at::date ASC", startDate, endDate);

            List<OwnerAnalyticsDto.LabelValue> revTrends = querySeries(conn,
                    "SELECT created_at::date::text AS lbl, COALESCE(SUM(amount_inr), 0) AS val " +
                    "FROM public.payments WHERE status = 'PAID' AND created_at::date BETWEEN ? AND ? " +
                    "GROUP BY created_at::date ORDER BY created_at::date ASC", startDate, endDate);

            List<OwnerAnalyticsDto.FacilityMetric> topFac = queryTopFacilities(conn, startDate, endDate);

            return new AdminAnalyticsDto(
                    totalUsers, customers, owners, admins,
                    totalFac, appFac, pendFac, rejFac, suspFac,
                    buildings, floors, totalSlots, availSlots, occSlots, resSlots,
                    totalRes, activeSessions, compRes, cancRes,
                    totalPayVol, paidTx, resTrends, revTrends, topFac
            );
        }
    }

    public List<AdminAnalyticsDto.UserSummary> listUsers(String query) throws SQLException {
        String sql =
                "SELECT id, role::text AS role, full_name, created_at " +
                "FROM public.profiles " +
                (query != null && !query.isBlank() ? "WHERE full_name ILIKE ? " : "") +
                "ORDER BY created_at DESC LIMIT 100";
        List<AdminAnalyticsDto.UserSummary> list = new ArrayList<>();
        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (query != null && !query.isBlank()) {
                ps.setString(1, "%" + query.trim() + "%");
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new AdminAnalyticsDto.UserSummary(
                            rs.getObject("id", UUID.class),
                            rs.getString("role"),
                            rs.getString("full_name"),
                            rs.getObject("created_at", OffsetDateTime.class)
                    ));
                }
            }
        }
        return list;
    }

    public List<AdminAnalyticsDto.AuditLogEntry> listAuditLogs() throws SQLException {
        String sql =
                "SELECT l.id, l.admin_id, p.full_name AS admin_name, l.action, " +
                "       l.target_type, l.target_id, l.details, l.created_at " +
                "FROM public.admin_audit_logs l " +
                "JOIN public.profiles p ON p.id = l.admin_id " +
                "ORDER BY l.created_at DESC LIMIT 100";
        List<AdminAnalyticsDto.AuditLogEntry> list = new ArrayList<>();
        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new AdminAnalyticsDto.AuditLogEntry(
                        rs.getObject("id", UUID.class),
                        rs.getObject("admin_id", UUID.class),
                        rs.getString("admin_name"),
                        rs.getString("action"),
                        rs.getString("target_type"),
                        rs.getObject("target_id", UUID.class),
                        rs.getString("details"),
                        rs.getObject("created_at", OffsetDateTime.class)
                ));
            }
        }
        return list;
    }

    private static int queryCount(Connection conn, String sql) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    private static List<OwnerAnalyticsDto.LabelValue> querySeries(
            Connection conn, String sql, LocalDate start, LocalDate end) throws SQLException {
        List<OwnerAnalyticsDto.LabelValue> list = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setObject(1, start);
            ps.setObject(2, end);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new OwnerAnalyticsDto.LabelValue(rs.getString("lbl"), rs.getBigDecimal("val")));
                }
            }
        }
        return list;
    }

    private static List<OwnerAnalyticsDto.FacilityMetric> queryTopFacilities(
            Connection conn, LocalDate start, LocalDate end) throws SQLException {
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
                "ORDER BY res_cnt DESC, rev_inr DESC LIMIT 10";
        List<OwnerAnalyticsDto.FacilityMetric> list = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setObject(1, start);
            ps.setObject(2, end);
            ps.setObject(3, start);
            ps.setObject(4, end);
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
