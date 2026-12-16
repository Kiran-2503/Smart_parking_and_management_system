package com.smartpark.controller;

import com.smartpark.dto.OwnerDashboardDto;
import com.smartpark.dto.OwnerFacilityDto;
import com.smartpark.model.Profile;
import com.smartpark.security.AuthFilter;
import com.smartpark.service.OwnerFacilityService;
import com.smartpark.util.JsonResponseUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.sql.SQLException;
import java.util.List;

/**
 * Owner dashboard endpoint: GET /api/owner/dashboard
 * Protected by AuthFilter (OWNER or ADMIN).
 */
@WebServlet(name = "OwnerDashboardServlet", urlPatterns = {"/api/owner/dashboard"})
public class OwnerDashboardServlet extends HttpServlet {

    private transient OwnerFacilityService facilityService;

    @Override
    public void init() {
        this.facilityService = new OwnerFacilityService();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        Profile actor = (Profile) request.getAttribute(AuthFilter.ATTR_AUTH_PROFILE);
        if (actor == null) {
            JsonResponseUtil.writeJson(response, HttpServletResponse.SC_UNAUTHORIZED,
                    "{\"error\":\"Unauthorized\"}");
            return;
        }

        try {
            OwnerDashboardDto dashboard = facilityService.getDashboard(actor);
            JsonResponseUtil.writeJson(response, HttpServletResponse.SC_OK, serializeDashboard(dashboard));
        } catch (SecurityException ex) {
            JsonResponseUtil.writeJson(response, HttpServletResponse.SC_FORBIDDEN,
                    "{\"error\":\"" + JsonResponseUtil.escapeJson(ex.getMessage()) + "\"}");
        } catch (SQLException ex) {
            JsonResponseUtil.writeJson(response, HttpServletResponse.SC_SERVICE_UNAVAILABLE,
                    "{\"error\":\"Unable to load owner dashboard.\"}");
        }
    }

    private static String serializeDashboard(OwnerDashboardDto dto) {
        StringBuilder sb = new StringBuilder();
        sb.append("{")
          .append("\"totalFacilities\":").append(dto.getTotalFacilities()).append(",")
          .append("\"approvedCount\":").append(dto.getApprovedCount()).append(",")
          .append("\"pendingCount\":").append(dto.getPendingCount()).append(",")
          .append("\"rejectedCount\":").append(dto.getRejectedCount()).append(",")
          .append("\"changesRequestedCount\":").append(dto.getChangesRequestedCount()).append(",")
          .append("\"suspendedCount\":").append(dto.getSuspendedCount()).append(",")
          .append("\"facilities\":[");

        List<OwnerFacilityDto> list = dto.getFacilities();
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) sb.append(',');
            sb.append(OwnerFacilityServlet.serializeFacility(list.get(i)));
        }
        sb.append("]}");
        return sb.toString();
    }
}
