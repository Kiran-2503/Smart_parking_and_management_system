package com.smartpark.controller;

import com.smartpark.dto.AdminAnalyticsDto;
import com.smartpark.dto.OwnerAnalyticsDto;
import com.smartpark.model.Profile;
import com.smartpark.service.AdminAnalyticsService;
import com.smartpark.util.JsonResponseUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.io.PrintWriter;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

/**
 * Admin platform analytics, user governance, and audit trail servlet:
 *   GET /api/admin/analytics?startDate=...&endDate=...
 *   GET /api/admin/analytics/export?startDate=...&endDate=...
 *   GET /api/admin/analytics/users?q=...
 *   GET /api/admin/analytics/audit-logs
 */
@WebServlet(name = "AdminAnalyticsServlet", urlPatterns = {"/api/admin/analytics", "/api/admin/analytics/*"})
public class AdminAnalyticsServlet extends HttpServlet {

    private transient AdminAnalyticsService analyticsService;

    @Override
    public void init() {
        this.analyticsService = new AdminAnalyticsService();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        Profile actor = OwnerServletHelper.requireActor(request, response);
        if (actor == null) return;

        String[] parts = OwnerServletHelper.splitPath(request.getPathInfo());
        try {
            if (parts.length == 1 && "users".equals(parts[0])) {
                List<AdminAnalyticsDto.UserSummary> users = analyticsService.listUsers(actor, request.getParameter("q"));
                JsonResponseUtil.writeJson(response, HttpServletResponse.SC_OK, serializeUsers(users));
                return;
            }
            if (parts.length == 1 && "audit-logs".equals(parts[0])) {
                List<AdminAnalyticsDto.AuditLogEntry> logs = analyticsService.listAuditLogs(actor);
                JsonResponseUtil.writeJson(response, HttpServletResponse.SC_OK, serializeAuditLogs(logs));
                return;
            }

            LocalDate startDate = parseOptionalDate(request.getParameter("startDate"), "startDate");
            LocalDate endDate = parseOptionalDate(request.getParameter("endDate"), "endDate");
            AdminAnalyticsDto dto = analyticsService.getPlatformAnalytics(actor, startDate, endDate);

            if (parts.length == 1 && "export".equals(parts[0])) {
                String csv = analyticsService.toCsv(dto);
                response.setStatus(HttpServletResponse.SC_OK);
                response.setContentType("text/csv; charset=UTF-8");
                response.setHeader("Content-Disposition", "attachment; filename=\"smartpark-platform-report.csv\"");
                try (PrintWriter w = response.getWriter()) {
                    w.write(csv);
                }
                return;
            }

            JsonResponseUtil.writeJson(response, HttpServletResponse.SC_OK, serializeAnalytics(dto));
        } catch (Exception ex) {
            OwnerServletHelper.handleException(response, ex);
        }
    }

    private static LocalDate parseOptionalDate(String raw, String field) {
        if (raw == null || raw.isBlank()) return null;
        try {
            return LocalDate.parse(raw.trim());
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException("Invalid date format for " + field + " (expected YYYY-MM-DD).");
        }
    }

    private static String serializeAnalytics(AdminAnalyticsDto d) {
        return "{" +
                "\"totalUsers\":" + d.getTotalUsers() + "," +
                "\"customerCount\":" + d.getCustomerCount() + "," +
                "\"ownerCount\":" + d.getOwnerCount() + "," +
                "\"adminCount\":" + d.getAdminCount() + "," +
                "\"totalFacilities\":" + d.getTotalFacilities() + "," +
                "\"approvedFacilities\":" + d.getApprovedFacilities() + "," +
                "\"pendingFacilities\":" + d.getPendingFacilities() + "," +
                "\"rejectedFacilities\":" + d.getRejectedFacilities() + "," +
                "\"suspendedFacilities\":" + d.getSuspendedFacilities() + "," +
                "\"totalBuildings\":" + d.getTotalBuildings() + "," +
                "\"totalFloors\":" + d.getTotalFloors() + "," +
                "\"totalSlots\":" + d.getTotalSlots() + "," +
                "\"availableSlots\":" + d.getAvailableSlots() + "," +
                "\"occupiedSlots\":" + d.getOccupiedSlots() + "," +
                "\"reservedSlots\":" + d.getReservedSlots() + "," +
                "\"totalReservations\":" + d.getTotalReservations() + "," +
                "\"activeSessions\":" + d.getActiveSessions() + "," +
                "\"completedReservations\":" + d.getCompletedReservations() + "," +
                "\"cancelledReservations\":" + d.getCancelledReservations() + "," +
                "\"totalPaymentVolume\":" + d.getTotalPaymentVolume().toPlainString() + "," +
                "\"paidTransactions\":" + d.getPaidTransactions() + "," +
                "\"reservationTrends\":" + serializeSeries(d.getReservationTrends()) + "," +
                "\"revenueTrends\":" + serializeSeries(d.getRevenueTrends()) + "," +
                "\"topFacilities\":" + serializeTopFacilities(d.getTopFacilities()) +
                "}";
    }

    private static String serializeSeries(List<OwnerAnalyticsDto.LabelValue> list) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) sb.append(',');
            OwnerAnalyticsDto.LabelValue lv = list.get(i);
            sb.append("{\"label\":\"").append(JsonResponseUtil.escapeJson(lv.getLabel())).append("\",")
              .append("\"value\":").append(lv.getValue().toPlainString()).append("}");
        }
        sb.append("]");
        return sb.toString();
    }

    private static String serializeTopFacilities(List<OwnerAnalyticsDto.FacilityMetric> list) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) sb.append(',');
            OwnerAnalyticsDto.FacilityMetric m = list.get(i);
            sb.append("{")
              .append("\"facilityId\":\"").append(m.getFacilityId()).append("\",")
              .append("\"facilityName\":\"").append(JsonResponseUtil.escapeJson(m.getFacilityName())).append("\",")
              .append("\"totalSlots\":").append(m.getTotalSlots()).append(",")
              .append("\"availableSlots\":").append(m.getAvailableSlots()).append(",")
              .append("\"reservationsCount\":").append(m.getReservationsCount()).append(",")
              .append("\"revenueInr\":").append(m.getRevenueInr().toPlainString())
              .append("}");
        }
        sb.append("]");
        return sb.toString();
    }

    private static String serializeUsers(List<AdminAnalyticsDto.UserSummary> users) {
        StringBuilder sb = new StringBuilder("{\"items\":[");
        for (int i = 0; i < users.size(); i++) {
            if (i > 0) sb.append(',');
            AdminAnalyticsDto.UserSummary u = users.get(i);
            sb.append("{")
              .append("\"id\":\"").append(u.id).append("\",")
              .append("\"role\":\"").append(JsonResponseUtil.escapeJson(u.role)).append("\",")
              .append("\"fullName\":\"").append(JsonResponseUtil.escapeJson(u.fullName)).append("\",")
              .append("\"createdAt\":\"").append(u.createdAt).append("\"")
              .append("}");
        }
        sb.append("]}");
        return sb.toString();
    }

    private static String serializeAuditLogs(List<AdminAnalyticsDto.AuditLogEntry> logs) {
        StringBuilder sb = new StringBuilder("{\"items\":[");
        for (int i = 0; i < logs.size(); i++) {
            if (i > 0) sb.append(',');
            AdminAnalyticsDto.AuditLogEntry l = logs.get(i);
            sb.append("{")
              .append("\"id\":\"").append(l.id).append("\",")
              .append("\"adminName\":\"").append(JsonResponseUtil.escapeJson(l.adminName)).append("\",")
              .append("\"action\":\"").append(JsonResponseUtil.escapeJson(l.action)).append("\",")
              .append("\"targetType\":\"").append(JsonResponseUtil.escapeJson(l.targetType)).append("\",")
              .append("\"targetId\":\"").append(l.targetId).append("\",")
              .append("\"details\":").append(l.details == null ? "null" : "\"" + JsonResponseUtil.escapeJson(l.details) + "\"").append(",")
              .append("\"createdAt\":\"").append(l.createdAt).append("\"")
              .append("}");
        }
        sb.append("]}");
        return sb.toString();
    }
}
