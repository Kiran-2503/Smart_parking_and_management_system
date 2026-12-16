package com.smartpark.controller;

import com.smartpark.dto.OwnerAnalyticsDto;
import com.smartpark.model.Profile;
import com.smartpark.service.OwnerAnalyticsService;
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
import java.util.UUID;

/**
 * Owner analytics & CSV export servlet:
 *   GET /api/owner/analytics
 *   GET /api/owner/analytics/export
 */
@WebServlet(name = "OwnerAnalyticsServlet", urlPatterns = {"/api/owner/analytics", "/api/owner/analytics/*"})
public class OwnerAnalyticsServlet extends HttpServlet {

    private transient OwnerAnalyticsService analyticsService;

    @Override
    public void init() {
        this.analyticsService = new OwnerAnalyticsService();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        Profile actor = OwnerServletHelper.requireActor(request, response);
        if (actor == null) return;

        String[] parts = OwnerServletHelper.splitPath(request.getPathInfo());
        try {
            UUID facilityId = parseOptionalUuid(request.getParameter("facilityId"));
            LocalDate startDate = parseOptionalDate(request.getParameter("startDate"), "startDate");
            LocalDate endDate = parseOptionalDate(request.getParameter("endDate"), "endDate");

            OwnerAnalyticsDto dto = analyticsService.getAnalytics(actor, facilityId, startDate, endDate);

            if (parts.length == 1 && "export".equals(parts[0])) {
                String csv = analyticsService.toCsv(dto);
                response.setStatus(HttpServletResponse.SC_OK);
                response.setContentType("text/csv; charset=UTF-8");
                response.setHeader("Content-Disposition", "attachment; filename=\"smartpark-analytics.csv\"");
                try (PrintWriter w = response.getWriter()) {
                    w.write(csv);
                }
                return;
            }

            JsonResponseUtil.writeJson(response, HttpServletResponse.SC_OK, serialize(dto));
        } catch (Exception ex) {
            OwnerServletHelper.handleException(response, ex);
        }
    }

    private static UUID parseOptionalUuid(String raw) {
        if (raw == null || raw.isBlank()) return null;
        return OwnerServletHelper.parseUuid(raw.trim(), "facilityId");
    }

    private static LocalDate parseOptionalDate(String raw, String field) {
        if (raw == null || raw.isBlank()) return null;
        try {
            return LocalDate.parse(raw.trim());
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException("Invalid date format for " + field + " (expected YYYY-MM-DD).");
        }
    }

    private static String serialize(OwnerAnalyticsDto d) {
        return "{" +
                "\"totalRevenue\":" + d.getTotalRevenue().toPlainString() + "," +
                "\"todayRevenue\":" + d.getTodayRevenue().toPlainString() + "," +
                "\"monthlyRevenue\":" + d.getMonthlyRevenue().toPlainString() + "," +
                "\"totalReservations\":" + d.getTotalReservations() + "," +
                "\"activeSessions\":" + d.getActiveSessions() + "," +
                "\"completedReservations\":" + d.getCompletedReservations() + "," +
                "\"cancelledReservations\":" + d.getCancelledReservations() + "," +
                "\"averageBookingValue\":" + d.getAverageBookingValue().toPlainString() + "," +
                "\"occupancyRatePercent\":" + d.getOccupancyRatePercent() + "," +
                "\"availableSlots\":" + d.getAvailableSlots() + "," +
                "\"totalSlots\":" + d.getTotalSlots() + "," +
                "\"dailyRevenue\":" + serializeSeries(d.getDailyRevenue()) + "," +
                "\"dailyReservations\":" + serializeSeries(d.getDailyReservations()) + "," +
                "\"peakHours\":" + serializeSeries(d.getPeakHours()) + "," +
                "\"paymentMethods\":" + serializeSeries(d.getPaymentMethods()) + "," +
                "\"facilityPerformance\":" + serializeFacilityPerformance(d.getFacilityPerformance()) +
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

    private static String serializeFacilityPerformance(List<OwnerAnalyticsDto.FacilityMetric> list) {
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
}
