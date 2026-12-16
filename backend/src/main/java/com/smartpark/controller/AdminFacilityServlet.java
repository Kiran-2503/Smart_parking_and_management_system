package com.smartpark.controller;

import com.smartpark.dto.AdminFacilityDto;
import com.smartpark.model.Profile;
import com.smartpark.service.AdminFacilityService;
import com.smartpark.util.JsonRequestUtil;
import com.smartpark.util.JsonResponseUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Administrator facility approval servlet:
 *   GET  /api/admin/facilities
 *   POST /api/admin/facilities/{id}/approve
 *   POST /api/admin/facilities/{id}/reject
 *   POST /api/admin/facilities/{id}/request-changes
 *   POST /api/admin/facilities/{id}/suspend
 */
@WebServlet(name = "AdminFacilityServlet", urlPatterns = {"/api/admin/facilities", "/api/admin/facilities/*"})
public class AdminFacilityServlet extends HttpServlet {

    private transient AdminFacilityService adminService;

    @Override
    public void init() {
        this.adminService = new AdminFacilityService();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        Profile actor = OwnerServletHelper.requireActor(request, response);
        if (actor == null) return;

        try {
            List<AdminFacilityDto> list = adminService.listAllFacilities(actor);
            StringBuilder sb = new StringBuilder("{\"items\":[");
            for (int i = 0; i < list.size(); i++) {
                if (i > 0) sb.append(',');
                sb.append(serializeFacility(list.get(i)));
            }
            sb.append("]}");
            JsonResponseUtil.writeJson(response, HttpServletResponse.SC_OK, sb.toString());
        } catch (Exception ex) {
            OwnerServletHelper.handleException(response, ex);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        Profile actor = OwnerServletHelper.requireActor(request, response);
        if (actor == null) return;

        String[] parts = OwnerServletHelper.splitPath(request.getPathInfo());
        if (parts.length != 2) {
            JsonResponseUtil.writeJson(response, HttpServletResponse.SC_NOT_FOUND,
                    "{\"error\":\"Endpoint not found.\"}");
            return;
        }

        try {
            UUID facilityId = OwnerServletHelper.parseUuid(parts[0], "facility ID");
            String action = parts[1];
            AdminFacilityDto updated;
            if ("approve".equals(action)) {
                updated = adminService.approve(actor, facilityId);
            } else {
                String body = JsonRequestUtil.readBody(request);
                Map<String, Object> map = body.isBlank() ? Map.of() : JsonRequestUtil.parseJsonObject(body);
                String reason = JsonRequestUtil.getString(map, "reason");
                updated = switch (action) {
                    case "reject" -> adminService.reject(actor, facilityId, reason);
                    case "request-changes" -> adminService.requestChanges(actor, facilityId, reason);
                    case "suspend" -> adminService.suspend(actor, facilityId, reason);
                    default -> throw new IllegalArgumentException("Unsupported admin action: " + action);
                };
            }
            JsonResponseUtil.writeJson(response, HttpServletResponse.SC_OK, serializeFacility(updated));
        } catch (Exception ex) {
            OwnerServletHelper.handleException(response, ex);
        }
    }

    private static String serializeFacility(AdminFacilityDto f) {
        return "{" +
                "\"id\":\"" + f.getId() + "\"," +
                "\"ownerId\":\"" + f.getOwnerId() + "\"," +
                "\"ownerName\":\"" + JsonResponseUtil.escapeJson(f.getOwnerName()) + "\"," +
                "\"ownerPhone\":" + jsonStringOrNull(f.getOwnerPhone()) + "," +
                "\"name\":\"" + JsonResponseUtil.escapeJson(f.getName()) + "\"," +
                "\"description\":" + jsonStringOrNull(f.getDescription()) + "," +
                "\"address\":\"" + JsonResponseUtil.escapeJson(f.getAddress()) + "\"," +
                "\"locality\":" + jsonStringOrNull(f.getLocality()) + "," +
                "\"approvalStatus\":\"" + JsonResponseUtil.escapeJson(f.getApprovalStatus()) + "\"," +
                "\"is24Hours\":" + f.is24Hours() + "," +
                "\"createdAt\":" + jsonStringOrNull(f.getCreatedAt() != null ? f.getCreatedAt().toString() : null) + "," +
                "\"updatedAt\":" + jsonStringOrNull(f.getUpdatedAt() != null ? f.getUpdatedAt().toString() : null) +
                "}";
    }

    private static String jsonStringOrNull(String value) {
        return value == null ? "null" : "\"" + JsonResponseUtil.escapeJson(value) + "\"";
    }
}
