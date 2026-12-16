package com.smartpark.controller;

import com.smartpark.dto.BuildingRequestDto;
import com.smartpark.dto.OwnerFacilityDto;
import com.smartpark.dto.OwnerFacilityRequestDto;
import com.smartpark.model.ParkingBuilding;
import com.smartpark.model.Profile;
import com.smartpark.security.AuthFilter;
import com.smartpark.service.OwnerFacilityService;
import com.smartpark.service.OwnerStructureService;
import com.smartpark.util.JsonRequestUtil;
import com.smartpark.util.JsonResponseUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.UUID;

/**
 * Owner-scoped parking facility management servlet:
 *   GET    /api/owner/facilities
 *   POST   /api/owner/facilities
 *   GET    /api/owner/facilities/{id}
 *   PUT    /api/owner/facilities/{id}
 *   DELETE /api/owner/facilities/{id}
 *   POST   /api/owner/facilities/{id}/resubmit
 */
@WebServlet(name = "OwnerFacilityServlet", urlPatterns = {"/api/owner/facilities", "/api/owner/facilities/*"})
public class OwnerFacilityServlet extends HttpServlet {

    private transient OwnerFacilityService facilityService;
    private transient OwnerStructureService structureService;

    @Override
    public void init() {
        this.facilityService = new OwnerFacilityService();
        this.structureService = new OwnerStructureService();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        Profile actor = requireActor(request, response);
        if (actor == null) return;

        String pathInfo = request.getPathInfo();
        try {
            if (pathInfo == null || "/".equals(pathInfo)) {
                List<OwnerFacilityDto> list = facilityService.listFacilities(actor);
                StringBuilder sb = new StringBuilder("{\"items\":[");
                for (int i = 0; i < list.size(); i++) {
                    if (i > 0) sb.append(',');
                    sb.append(serializeFacility(list.get(i)));
                }
                sb.append("]}");
                JsonResponseUtil.writeJson(response, HttpServletResponse.SC_OK, sb.toString());
            } else {
                String[] parts = OwnerServletHelper.splitPath(pathInfo);
                if (parts.length == 2 && "buildings".equals(parts[1])) {
                    UUID facilityId = parseUuid(parts[0]);
                    List<ParkingBuilding> buildings = structureService.listBuildings(actor, facilityId);
                    JsonResponseUtil.writeJson(response, HttpServletResponse.SC_OK,
                            OwnerServletHelper.serializeBuildings(buildings));
                } else {
                    UUID facilityId = parseSingleUuid(pathInfo);
                    OwnerFacilityDto dto = facilityService.getFacility(actor, facilityId);
                    JsonResponseUtil.writeJson(response, HttpServletResponse.SC_OK, serializeFacility(dto));
                }
            }
        } catch (Exception ex) {
            handleException(response, ex);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        Profile actor = requireActor(request, response);
        if (actor == null) return;

        String pathInfo = request.getPathInfo();
        try {
            if (pathInfo == null || "/".equals(pathInfo)) {
                OwnerFacilityRequestDto reqDto = parseRequestBody(request);
                OwnerFacilityDto created = facilityService.createFacility(actor, reqDto);
                JsonResponseUtil.writeJson(response, HttpServletResponse.SC_CREATED, serializeFacility(created));
            } else {
                String trimmed = pathInfo.startsWith("/") ? pathInfo.substring(1) : pathInfo;
                String[] parts = trimmed.split("/");
                if (parts.length == 2 && "resubmit".equals(parts[1])) {
                    UUID facilityId = parseUuid(parts[0]);
                    OwnerFacilityDto updated = facilityService.resubmitFacility(actor, facilityId);
                    JsonResponseUtil.writeJson(response, HttpServletResponse.SC_OK, serializeFacility(updated));
                } else if (parts.length == 2 && "buildings".equals(parts[1])) {
                    UUID facilityId = parseUuid(parts[0]);
                    Map<String, Object> map = JsonRequestUtil.parseJsonObject(JsonRequestUtil.readBody(request));
                    Integer version = JsonRequestUtil.getInteger(map, "assetVersion");
                    BuildingRequestDto reqDto = new BuildingRequestDto(
                            JsonRequestUtil.getString(map, "name"),
                            JsonRequestUtil.getString(map, "assetReference"),
                            JsonRequestUtil.getString(map, "templateKey"),
                            version != null ? version : 1
                    );
                    ParkingBuilding created = structureService.createBuilding(actor, facilityId, reqDto);
                    JsonResponseUtil.writeJson(response, HttpServletResponse.SC_CREATED,
                            OwnerServletHelper.serializeBuilding(created));
                } else {
                    JsonResponseUtil.writeJson(response, HttpServletResponse.SC_NOT_FOUND,
                            "{\"error\":\"Endpoint not found.\"}");
                }
            }
        } catch (Exception ex) {
            handleException(response, ex);
        }
    }

    @Override
    protected void doPut(HttpServletRequest request, HttpServletResponse response) throws IOException {
        Profile actor = requireActor(request, response);
        if (actor == null) return;

        try {
            UUID facilityId = parseSingleUuid(request.getPathInfo());
            OwnerFacilityRequestDto reqDto = parseRequestBody(request);
            OwnerFacilityDto updated = facilityService.updateFacility(actor, facilityId, reqDto);
            JsonResponseUtil.writeJson(response, HttpServletResponse.SC_OK, serializeFacility(updated));
        } catch (Exception ex) {
            handleException(response, ex);
        }
    }

    @Override
    protected void doDelete(HttpServletRequest request, HttpServletResponse response) throws IOException {
        Profile actor = requireActor(request, response);
        if (actor == null) return;

        try {
            UUID facilityId = parseSingleUuid(request.getPathInfo());
            facilityService.deleteFacility(actor, facilityId);
            JsonResponseUtil.writeJson(response, HttpServletResponse.SC_OK, "{\"deleted\":true}");
        } catch (Exception ex) {
            handleException(response, ex);
        }
    }

    private static Profile requireActor(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        Profile actor = (Profile) request.getAttribute(AuthFilter.ATTR_AUTH_PROFILE);
        if (actor == null) {
            JsonResponseUtil.writeJson(response, HttpServletResponse.SC_UNAUTHORIZED,
                    "{\"error\":\"Unauthorized\"}");
            return null;
        }
        return actor;
    }

    private static UUID parseSingleUuid(String pathInfo) {
        if (pathInfo == null || "/".equals(pathInfo)) {
            throw new IllegalArgumentException("Facility ID is required.");
        }
        String trimmed = pathInfo.startsWith("/") ? pathInfo.substring(1) : pathInfo;
        if (trimmed.contains("/")) {
            throw new IllegalArgumentException("Invalid facility path.");
        }
        return parseUuid(trimmed);
    }

    private static UUID parseUuid(String raw) {
        try {
            return UUID.fromString(raw);
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Invalid facility ID format.");
        }
    }

    private static OwnerFacilityRequestDto parseRequestBody(HttpServletRequest request) throws IOException {
        String body = JsonRequestUtil.readBody(request);
        Map<String, Object> map = JsonRequestUtil.parseJsonObject(body);

        String name = JsonRequestUtil.getString(map, "name");
        String description = JsonRequestUtil.getString(map, "description");
        String address = JsonRequestUtil.getString(map, "address");
        String locality = JsonRequestUtil.getString(map, "locality");
        BigDecimal lat = JsonRequestUtil.getBigDecimal(map, "latitude");
        BigDecimal lng = JsonRequestUtil.getBigDecimal(map, "longitude");
        Object hoursObj = map.get("operatingHours");
        String operatingHoursJson = hoursObj != null ? hoursObj.toString() : "{}";
        Boolean is24Hours = JsonRequestUtil.getBoolean(map, "is24Hours");

        return new OwnerFacilityRequestDto(
                name,
                description,
                address,
                locality,
                lat,
                lng,
                operatingHoursJson,
                Boolean.TRUE.equals(is24Hours)
        );
    }

    private static void handleException(HttpServletResponse response, Exception ex) throws IOException {
        if (ex instanceof IllegalArgumentException) {
            JsonResponseUtil.writeJson(response, HttpServletResponse.SC_BAD_REQUEST,
                    "{\"error\":\"" + JsonResponseUtil.escapeJson(ex.getMessage()) + "\"}");
        } else if (ex instanceof SecurityException) {
            JsonResponseUtil.writeJson(response, HttpServletResponse.SC_FORBIDDEN,
                    "{\"error\":\"" + JsonResponseUtil.escapeJson(ex.getMessage()) + "\"}");
        } else if (ex instanceof NoSuchElementException) {
            JsonResponseUtil.writeJson(response, HttpServletResponse.SC_NOT_FOUND,
                    "{\"error\":\"" + JsonResponseUtil.escapeJson(ex.getMessage()) + "\"}");
        } else if (ex instanceof IllegalStateException) {
            JsonResponseUtil.writeJson(response, HttpServletResponse.SC_CONFLICT,
                    "{\"error\":\"" + JsonResponseUtil.escapeJson(ex.getMessage()) + "\"}");
        } else if (ex instanceof SQLException) {
            JsonResponseUtil.writeJson(response, HttpServletResponse.SC_SERVICE_UNAVAILABLE,
                    "{\"error\":\"Database operation failed.\"}");
        } else {
            JsonResponseUtil.writeJson(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    "{\"error\":\"Unexpected server error.\"}");
        }
    }

    static String serializeFacility(OwnerFacilityDto f) {
        return "{" +
                "\"id\":\"" + f.getId() + "\"," +
                "\"ownerId\":\"" + f.getOwnerId() + "\"," +
                "\"name\":\"" + JsonResponseUtil.escapeJson(f.getName()) + "\"," +
                "\"description\":" + jsonStringOrNull(f.getDescription()) + "," +
                "\"address\":\"" + JsonResponseUtil.escapeJson(f.getAddress()) + "\"," +
                "\"locality\":" + jsonStringOrNull(f.getLocality()) + "," +
                "\"latitude\":" + (f.getLatitude() != null ? f.getLatitude().toPlainString() : "null") + "," +
                "\"longitude\":" + (f.getLongitude() != null ? f.getLongitude().toPlainString() : "null") + "," +
                "\"approvalStatus\":\"" + JsonResponseUtil.escapeJson(f.getApprovalStatus()) + "\"," +
                "\"operatingHours\":" + (f.getOperatingHoursJson() != null ? f.getOperatingHoursJson() : "{}") + "," +
                "\"is24Hours\":" + f.is24Hours() + "," +
                "\"buildingCount\":" + f.getBuildingCount() + "," +
                "\"totalSlots\":" + f.getTotalSlots() + "," +
                "\"availableSlots\":" + f.getAvailableSlots() + "," +
                "\"createdAt\":" + jsonStringOrNull(f.getCreatedAt() != null ? f.getCreatedAt().toString() : null) + "," +
                "\"updatedAt\":" + jsonStringOrNull(f.getUpdatedAt() != null ? f.getUpdatedAt().toString() : null) +
                "}";
    }

    private static String jsonStringOrNull(String value) {
        return value == null ? "null" : "\"" + JsonResponseUtil.escapeJson(value) + "\"";
    }
}
