package com.smartpark.controller;

import com.smartpark.dto.FacilityDetailDto;
import com.smartpark.dto.FacilitySummaryDto;
import com.smartpark.service.FacilityDiscoveryService;
import com.smartpark.util.JsonResponseUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Public read-only servlet for discovering APPROVED parking facilities.
 * Supports GET /api/facilities and GET /api/facilities/{id}.
 */
@WebServlet(name = "FacilityServlet", urlPatterns = {"/api/facilities", "/api/facilities/*"})
public class FacilityServlet extends HttpServlet {

    private transient FacilityDiscoveryService discoveryService;

    @Override
    public void init() {
        this.discoveryService = new FacilityDiscoveryService();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        String pathInfo = request.getPathInfo();
        try {
            if (pathInfo == null || "/".equals(pathInfo)) {
                handleList(request, response);
            } else {
                handleDetail(pathInfo, response);
            }
        } catch (IllegalArgumentException ex) {
            JsonResponseUtil.writeJson(response, HttpServletResponse.SC_BAD_REQUEST,
                    "{\"error\":\"" + JsonResponseUtil.escapeJson(ex.getMessage()) + "\"}");
        } catch (SQLException ex) {
            JsonResponseUtil.writeJson(response, HttpServletResponse.SC_SERVICE_UNAVAILABLE,
                    "{\"error\":\"Unable to query parking facilities.\"}");
        }
    }

    private void handleList(HttpServletRequest request, HttpServletResponse response)
            throws SQLException, IOException {
        String query = request.getParameter("q");
        Double lat = parseOptionalDouble(request.getParameter("lat"), "lat");
        Double lng = parseOptionalDouble(request.getParameter("lng"), "lng");
        Double radiusKm = parseOptionalDouble(request.getParameter("radiusKm"), "radiusKm");
        boolean evOnly = Boolean.parseBoolean(request.getParameter("evOnly"));
        boolean accessibleOnly = Boolean.parseBoolean(request.getParameter("accessibleOnly"));
        boolean availableOnly = Boolean.parseBoolean(request.getParameter("availableOnly"));
        int page = parseOptionalInt(request.getParameter("page"), "page", FacilityDiscoveryService.DEFAULT_PAGE);
        int pageSize = parseOptionalInt(request.getParameter("pageSize"), "pageSize", FacilityDiscoveryService.DEFAULT_PAGE_SIZE);

        List<FacilitySummaryDto> facilities = discoveryService.searchFacilities(
                query, lat, lng, radiusKm, evOnly, accessibleOnly, availableOnly, page, pageSize
        );
        JsonResponseUtil.writeJson(response, HttpServletResponse.SC_OK, serializeList(facilities, page, pageSize));
    }

    private void handleDetail(String pathInfo, HttpServletResponse response)
            throws SQLException, IOException {
        String rawId = pathInfo.startsWith("/") ? pathInfo.substring(1) : pathInfo;
        if (rawId.contains("/")) {
            JsonResponseUtil.writeJson(response, HttpServletResponse.SC_NOT_FOUND,
                    "{\"error\":\"Facility endpoint not found.\"}");
            return;
        }

        UUID facilityId;
        try {
            facilityId = UUID.fromString(rawId);
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Invalid facility ID format.");
        }

        Optional<FacilityDetailDto> facilityOpt = discoveryService.getFacilityById(facilityId);
        if (facilityOpt.isEmpty()) {
            JsonResponseUtil.writeJson(response, HttpServletResponse.SC_NOT_FOUND,
                    "{\"error\":\"Facility not found.\"}");
            return;
        }
        JsonResponseUtil.writeJson(response, HttpServletResponse.SC_OK, serializeDetail(facilityOpt.get()));
    }

    private static Double parseOptionalDouble(String raw, String name) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return Double.parseDouble(raw.trim());
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Invalid numeric parameter: " + name);
        }
    }

    private static int parseOptionalInt(String raw, String name, int defaultValue) {
        if (raw == null || raw.isBlank()) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Invalid integer parameter: " + name);
        }
    }

    private static String serializeList(List<FacilitySummaryDto> list, int page, int pageSize) {
        StringBuilder sb = new StringBuilder();
        sb.append("{\"page\":").append(page)
          .append(",\"pageSize\":").append(pageSize)
          .append(",\"items\":[");
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) sb.append(',');
            FacilitySummaryDto f = list.get(i);
            sb.append("{")
              .append("\"id\":\"").append(f.getId()).append("\",")
              .append("\"name\":\"").append(JsonResponseUtil.escapeJson(f.getName())).append("\",")
              .append("\"address\":\"").append(JsonResponseUtil.escapeJson(f.getAddress())).append("\",")
              .append("\"locality\":").append(jsonStringOrNull(f.getLocality())).append(",")
              .append("\"latitude\":").append(f.getLatitude() != null ? f.getLatitude().toPlainString() : "null").append(",")
              .append("\"longitude\":").append(f.getLongitude() != null ? f.getLongitude().toPlainString() : "null").append(",")
              .append("\"is24Hours\":").append(f.is24Hours()).append(",")
              .append("\"totalSlots\":").append(f.getTotalSlots()).append(",")
              .append("\"availableSlots\":").append(f.getAvailableSlots()).append(",")
              .append("\"evSlots\":").append(f.getEvSlots()).append(",")
              .append("\"accessibleSlots\":").append(f.getAccessibleSlots()).append(",")
              .append("\"distanceKm\":").append(f.getDistanceKm() != null ? String.format(java.util.Locale.US, "%.2f", f.getDistanceKm()) : "null")
              .append("}");
        }
        sb.append("]}");
        return sb.toString();
    }

    private static String serializeDetail(FacilityDetailDto f) {
        StringBuilder sb = new StringBuilder();
        sb.append("{")
          .append("\"id\":\"").append(f.getId()).append("\",")
          .append("\"name\":\"").append(JsonResponseUtil.escapeJson(f.getName())).append("\",")
          .append("\"description\":").append(jsonStringOrNull(f.getDescription())).append(",")
          .append("\"address\":\"").append(JsonResponseUtil.escapeJson(f.getAddress())).append("\",")
          .append("\"locality\":").append(jsonStringOrNull(f.getLocality())).append(",")
          .append("\"latitude\":").append(f.getLatitude() != null ? f.getLatitude().toPlainString() : "null").append(",")
          .append("\"longitude\":").append(f.getLongitude() != null ? f.getLongitude().toPlainString() : "null").append(",")
          .append("\"operatingHours\":").append(f.getOperatingHoursJson() != null ? f.getOperatingHoursJson() : "{}").append(",")
          .append("\"is24Hours\":").append(f.is24Hours()).append(",")
          .append("\"totalSlots\":").append(f.getTotalSlots()).append(",")
          .append("\"availableSlots\":").append(f.getAvailableSlots()).append(",")
          .append("\"evSlots\":").append(f.getEvSlots()).append(",")
          .append("\"accessibleSlots\":").append(f.getAccessibleSlots()).append(",")
          .append("\"buildings\":[");
        List<FacilityDetailDto.BuildingSummary> buildings = f.getBuildings();
        for (int i = 0; i < buildings.size(); i++) {
            if (i > 0) sb.append(',');
            FacilityDetailDto.BuildingSummary b = buildings.get(i);
            sb.append("{")
              .append("\"id\":\"").append(b.getId()).append("\",")
              .append("\"name\":\"").append(JsonResponseUtil.escapeJson(b.getName())).append("\",")
              .append("\"assetReference\":").append(jsonStringOrNull(b.getAssetReference())).append(",")
              .append("\"templateKey\":").append(jsonStringOrNull(b.getTemplateKey())).append(",")
              .append("\"floors\":[");
            List<FacilityDetailDto.FloorSummary> floors = b.getFloors();
            for (int j = 0; j < floors.size(); j++) {
                if (j > 0) sb.append(',');
                FacilityDetailDto.FloorSummary fl = floors.get(j);
                sb.append("{")
                  .append("\"id\":\"").append(fl.getId()).append("\",")
                  .append("\"floorNumber\":").append(fl.getFloorNumber()).append(",")
                  .append("\"name\":\"").append(JsonResponseUtil.escapeJson(fl.getName())).append("\",")
                  .append("\"layoutReference\":").append(jsonStringOrNull(fl.getLayoutReference()))
                  .append("}");
            }
            sb.append("]}");
        }
        sb.append("]}");
        return sb.toString();
    }

    private static String jsonStringOrNull(String value) {
        return value == null ? "null" : "\"" + JsonResponseUtil.escapeJson(value) + "\"";
    }
}
