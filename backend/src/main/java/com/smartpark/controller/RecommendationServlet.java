package com.smartpark.controller;

import com.smartpark.dto.FacilityRecommendationDto;
import com.smartpark.service.RecommendationService;
import com.smartpark.util.JsonResponseUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.List;
import java.util.Locale;

/**
 * Public intelligent parking recommendation endpoint:
 *   GET /api/recommendations?lat=...&lng=...&evOnly=...&accessibleOnly=...&vehicleType=...&limit=...
 */
@WebServlet(name = "RecommendationServlet", urlPatterns = {"/api/recommendations"})
public class RecommendationServlet extends HttpServlet {

    private transient RecommendationService recommendationService;

    @Override
    public void init() {
        this.recommendationService = new RecommendationService();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        try {
            Double lat = parseOptionalDouble(request.getParameter("lat"), "lat");
            Double lng = parseOptionalDouble(request.getParameter("lng"), "lng");
            boolean evOnly = Boolean.parseBoolean(request.getParameter("evOnly"));
            boolean accessibleOnly = Boolean.parseBoolean(request.getParameter("accessibleOnly"));
            String vehicleType = request.getParameter("vehicleType");
            String limitRaw = request.getParameter("limit");
            int limit = (limitRaw == null || limitRaw.isBlank()) ? 5 : Integer.parseInt(limitRaw.trim());

            List<FacilityRecommendationDto> items = recommendationService.recommend(
                    lat, lng, evOnly, accessibleOnly, vehicleType, limit);
            JsonResponseUtil.writeJson(response, HttpServletResponse.SC_OK, serializeList(items));
        } catch (Exception ex) {
            OwnerServletHelper.handleException(response, ex);
        }
    }

    private static Double parseOptionalDouble(String raw, String name) {
        if (raw == null || raw.isBlank()) return null;
        try {
            return Double.parseDouble(raw.trim());
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Invalid numeric parameter: " + name);
        }
    }

    private static String serializeList(List<FacilityRecommendationDto> items) {
        StringBuilder sb = new StringBuilder("{\"items\":[");
        for (int i = 0; i < items.size(); i++) {
            if (i > 0) sb.append(',');
            FacilityRecommendationDto r = items.get(i);
            sb.append("{")
              .append("\"facilityId\":\"").append(r.getFacilityId()).append("\",")
              .append("\"name\":\"").append(JsonResponseUtil.escapeJson(r.getName())).append("\",")
              .append("\"address\":\"").append(JsonResponseUtil.escapeJson(r.getAddress())).append("\",")
              .append("\"locality\":").append(r.getLocality() == null ? "null" : "\"" + JsonResponseUtil.escapeJson(r.getLocality()) + "\"").append(",")
              .append("\"availableSlots\":").append(r.getAvailableSlots()).append(",")
              .append("\"totalSlots\":").append(r.getTotalSlots()).append(",")
              .append("\"evSlots\":").append(r.getEvSlots()).append(",")
              .append("\"accessibleSlots\":").append(r.getAccessibleSlots()).append(",")
              .append("\"averageRating\":").append(r.getAverageRating()).append(",")
              .append("\"reviewCount\":").append(r.getReviewCount()).append(",")
              .append("\"distanceKm\":").append(r.getDistanceKm() != null ? String.format(Locale.US, "%.2f", r.getDistanceKm()) : "null").append(",")
              .append("\"score\":").append(r.getScore()).append(",")
              .append("\"bestMatch\":").append(r.isBestMatch()).append(",")
              .append("\"reasons\":").append(serializeReasons(r.getReasons()))
              .append("}");
        }
        sb.append("]}");
        return sb.toString();
    }

    private static String serializeReasons(List<String> reasons) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < reasons.size(); i++) {
            if (i > 0) sb.append(',');
            sb.append('"').append(JsonResponseUtil.escapeJson(reasons.get(i))).append('"');
        }
        sb.append(']');
        return sb.toString();
    }
}
